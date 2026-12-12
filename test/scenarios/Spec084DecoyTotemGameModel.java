package scenarios;

import Exile.actors.ActorSprite;
import Exile.ui.AreaBanner;
import Exile.combat.GemType;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.SandSpitter;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.MARAUDER_IDLE;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 084-decoy-totem-game-model:
// Decoy Totem uses the game's own totem model and animations.
public final class Spec084DecoyTotemGameModel {
    private Spec084DecoyTotemGameModel() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("f18_totem_sheets", TotemSheets::new);
        registry.register("f18_totem_life_cycle", TotemLifeCycle::new);
        registry.register("f18_totem_frame_time", TotemFrameTime::new);
    }

    // Spec 084 (F18): the Decoy Totem drawn with the game's model. The runs in The Twilight Strand: the
    // Marauder at level 4 with Decoy Totem, three Drowned beside the totem's spot, a fourth further off
    // and a Sand Spitter, as in decoy_totem_use, and the totem put 250 px away.
    abstract static class TotemScript extends DecoyScript {
        protected static final String LIFE_SOURCE = "totem life cycle";
        // The totem's spot, then the monsters' places, from the player along the run's turn.
        protected static final double[] SPOT = {250, 0};
        protected static final double[][] DROWNED = {{370, -70}, {370, 70}, {390, 0}, {-33, 499}};
        protected static final double[] SPITTER = {490, 0};
        // Updates from a key press to the totem standing (the 1 s cast of spec 055, AC3).
        protected static final int CAST_UPDATES = 60;
        protected int tick;
        private int releaseAt = -1;
        private int key;
        protected double turn;
        protected double standX;
        protected double standY;
        private int placedSeen;
        protected final java.util.List<Monster> monsters = new java.util.ArrayList<>();

        // The player at level 4 with Decoy Totem, on open sand where the run's layout fits; after the
        // area's name banner is gone (it would cover the totem's name plate).
        protected void setUpRun() {
            then(AreaBanner.LIFE_UPDATES + 20, () -> {
                player.setLevel(4);
                wearVigilant(player, decoy, null, null);
                // Enough life that the Drowned chasing the player don't end the run.
                player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, LIFE_SOURCE));
                moveAwayFromSpawn();
                double[][] layout = new double[DROWNED.length + 2][];
                layout[0] = SPOT;
                System.arraycopy(DROWNED, 0, layout, 1, DROWNED.length);
                layout[layout.length - 1] = SPITTER;
                turn = openTurn(layout);
                player.respawn(player.getFeetX(), player.getFeetY());
                standX = player.getFeetX();
                standY = player.getFeetY();
                paintGroundAround(zone, player);
                key = keyOf(GemType.DECOY_TOTEM);
                note(String.format(java.util.Locale.ROOT, "setup: The Twilight Strand, Marauder level %d (life %.0f), %s "
                                + "in a Plate Vest, Decoy Totem on key %s; the player at (%.0f, %.0f), run turned %.0f degrees",
                        player.getLevel(), player.getLife(), gem(decoy), player.getSkillBar().getKeyName(slotOf(GemType.DECOY_TOTEM)),
                        standX, standY, Math.toDegrees(turn)));
            });
        }

        // Four Drowned that walk and attack, and a Sand Spitter (decoy_totem_use's layout).
        protected void addMonsters(long seed) {
            for (int i = 0; i < DROWNED.length; i++) {
                double[] at = turned(DROWNED[i], turn);
                monsters.add(addWalker(new Monster(at[0], at[1], seed + i)));
            }
            double[] spit = turned(SPITTER, turn);
            monsters.add(addWalker(new SandSpitter(spit[0], spit[1], seed + DROWNED.length + 1, 1)));
            StringBuilder places = new StringBuilder();
            double[] spot = turned(SPOT, turn);
            for (Monster monster : monsters) {
                places.append(String.format(java.util.Locale.ROOT, "%s %.0f px from the totem's spot; ",
                        monster.getTypeName(), Math.hypot(monster.getFeetX() - spot[0], monster.getFeetY() - spot[1])));
            }
            note("monsters: " + places);
        }

        protected Monster addWalker(Monster monster) {
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                    player.getFeetY() - monster.getFeetY()));
            zone.getInstance().addMonsterNow(monster);
            return monster;
        }

        protected void removeMonsters() {
            for (Monster monster : monsters) {
                zone.getInstance().removeMonsterNow(monster);
            }
            monsters.clear();
        }

        // The cursor on a point of the run (an offset from where the player stands, turned).
        protected void aimAt(double[] offset) {
            double[] at = turned(offset, turn);
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(at[0]), zone.getCamera().toScreenY(at[1])));
        }

        protected void press() {
            pressKey(game, key, true);
            releaseAt = tick + 1;
        }

        // True when Decoy Totem can be used now.
        protected boolean canCast() {
            return releaseAt < 0 && !player.getCooldowns().isOnCooldown(decoy) && player.canAct();
        }

        // What each monster went for at its last decision, and whether a totem taunts it.
        protected String targets() {
            StringBuilder text = new StringBuilder();
            for (Monster monster : monsters) {
                text.append(text.length() == 0 ? "" : ", ").append(monster.getTypeName()).append(" -> ")
                        .append(targetOf(monster)).append(monster.getTaunter() != null ? " (taunted)" : "");
            }
            return text.toString();
        }

        // A screen point over the totem and over no monster, for its name plate.
        protected java.awt.Point totemOnlyPoint(Totem totem) {
            int feetX = zone.getCamera().toScreenX(totem.getFeetX());
            int feetY = zone.getCamera().toScreenY(totem.getFeetY());
            for (int up = 40; up <= 120; up += 10) {
                for (int side : new int[]{0, -10, 10, -20, 20}) {
                    java.awt.Point point = new java.awt.Point(feetX + side, feetY - up);
                    if (zone.totemAt(point.x, point.y) == totem && zone.monsterAt(point.x, point.y) == null) {
                        return point;
                    }
                }
            }
            return new java.awt.Point(feetX, feetY - 40);
        }

        // The first open spot of these (offsets from the player) for a second totem.
        protected double[] secondSpot() {
            double[][] spots = {{250, 120}, {250, -120}, {170, 110}, {170, -110}, {330, 0}};
            for (double[] spot : spots) {
                double[] at = turned(spot, turn);
                if (zone.isOpenGround(at[0], at[1])) {
                    return spot;
                }
            }
            return spots[0];
        }

        // How a totem is drawn now and whether it still counts (a target, in the standing list).
        protected String drawState(Totem totem) {
            ActorSprite sheet = totem.currentSprite();
            return String.format(java.util.Locale.ROOT, "age %d updates (%.2f s), sheet %s frame %d of %d, sink start %s, "
                            + "valid target (standing list) = %b, in the sinking list = %b, life %.1f / %.0f",
                    totem.getAge(), totem.getAge() / 60.0, totem.currentSheet(), totem.currentFrame(),
                    sheet.getFrameCount(), totem.getSinkStart() < 0 ? "none" : String.valueOf(totem.getSinkStart()),
                    player.getTotems().contains(totem), player.getSinkingTotems().contains(totem), totem.getLife(),
                    totem.getMaximumLife());
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, key, false);
                releaseAt = -1;
            }
            boolean placed = zone.getCombat().getLog().getTotemsPlaced() > placedSeen;
            placedSeen = zone.getCombat().getLog().getTotemsPlaced();
            onUpdate(placed ? zone.getCombat().getLog().getLastTotem() : null);
        }

        // Every update, with the totem put down on it (or null).
        protected abstract void onUpdate(Totem placed);

        protected void finish() {
            player.getStats().removeSource(LIFE_SOURCE);
            game.stop();
        }
    }

    // AC2, AC3, AC5, AC6: a totem's rise, its stand after a Drowned hit and its sink before it expires
    // (the monsters taken away after the hit so it lives out its time); the same set-up again with the
    // totem killed by the Drowned; then two totems, the second put down while the first sinks.
    static class TotemLifeCycle extends TotemScript {
        // The rise shot: its second frame, the totem part-way out of the sand (the model climbs out in
        // its first three frames, then settles).
        private static final int RISE_SHOT_AGE = 8;
        // The sink shots: 12 updates into the 30-update sink (its frame 6 of 15), the totem part-way into
        // the sand (from its frame 8 on, all of it is under the ground line).
        private static final int SINK_SHOT = 12;
        private int phase;
        private Totem first;
        private Totem killed;
        private Totem old;
        private Totem fresh;
        private int idleShotAt = -1;
        private boolean sinkNoted;
        private int waitUntil;
        private boolean pressed;
        private int diedTick = -1;
        private boolean backNoted;
        private boolean secondPressed;
        private int twoShotAt = -1;

        @Override
        protected String name() {
            return "f18_totem_life_cycle";
        }

        @Override
        protected void script() {
            setUpRun();
            then(20, () -> {
                addMonsters(5510);
                aimAt(SPOT);
                phase = 1;
                press();
            });
            // The rest follows the updates (onUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        @Override
        protected void onUpdate(Totem placed) {
            switch (phase) {
                case 1 -> expiringRun(placed);
                case 2 -> killedRun(placed);
                case 3 -> twoTotems(placed);
                default -> {
                }
            }
        }

        // Run 1: the rise, the stand after a Drowned hit, then alone until its time is over.
        private void expiringRun(Totem placed) {
            if (placed != null) {
                first = placed;
                note(String.format(java.util.Locale.ROOT, "AC2 run 1: the totem put down (update 0 counts from here) at "
                                + "%.0f px from the player; %s; %s", Math.hypot(first.getFeetX() - standX,
                                first.getFeetY() - standY), drawState(first), totemState(first)));
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(first.getFeetX()),
                        zone.getCamera().toScreenY(first.getFeetY()) - 30));
            }
            if (first == null) {
                return;
            }
            int age = first.getAge();
            if (age == RISE_SHOT_AGE && first.getSinkStart() < 0) {
                FrameCapture.request("f18_totem_life_cycle_rise");
                note("AC2 shot f18_totem_life_cycle_rise at update " + age + " after the placing (the rise sheet "
                        + "plays " + first.currentSprite().getDuration() + " updates; its climb out of the sand is "
                        + "its frames 0-2): " + drawState(first) + "; totem under the mouse = "
                        + (zone.totemAt(game.getMouse().getX(), game.getMouse().getY()) == first));
            }
            if (idleShotAt < 0 && first.currentSheet().equals(Totem.IDLE_SHEET)
                    && first.getLife() < first.getMaximumLife()) {
                placeMouse(totemOnlyPoint(first));
                idleShotAt = age + 3;
            }
            if (age == idleShotAt) {
                FrameCapture.request("f18_totem_life_cycle_idle");
                note("AC2 shot f18_totem_life_cycle_idle at update " + age + " after the placing, after a Drowned hit: "
                        + drawState(first) + "; totem under the mouse = "
                        + (zone.totemAt(game.getMouse().getX(), game.getMouse().getY()) == first) + "; camera ("
                        + zone.getCamera().getX() + ", " + zone.getCamera().getY() + ")");
                note(String.format(java.util.Locale.ROOT, "AC5 run 1: the totem's life %.0f at the placing, %.1f now "
                        + "(blows aimed %d, landed %d); monsters: %s", first.getMaximumLife(), first.getLife(),
                        first.getBlowsAimed(), first.getBlowsLanded(), targets()));
            }
            if (idleShotAt >= 0 && age == idleShotAt + 2) {
                note("AC5 run 1: the monsters are taken away now, so the totem lives out its time");
                removeMonsters();
            }
            if (first.getSinkStart() >= 0 && !sinkNoted) {
                sinkNoted = true;
                placeMouse(totemOnlyPoint(first));
                note(String.format(java.util.Locale.ROOT, "AC5 run 1: the sink starts at update %d = %.2f s "
                                + "(7.5 +-0.1 = %b) with %d updates of its time left; %s", first.getSinkStart(),
                        first.getSinkStart() / 60.0, Math.abs(first.getSinkStart() / 60.0 - 7.5) <= 0.1,
                        first.getUpdatesLeft(), drawState(first)));
            }
            if (first.getSinkStart() >= 0 && age == first.getSinkStart() + SINK_SHOT) {
                FrameCapture.request("f18_totem_life_cycle_sink");
                note("AC2 shot f18_totem_life_cycle_sink at update " + age + " after the placing ("
                        + (age - first.getSinkStart()) + " updates into the " + Totem.SINK_UPDATES + "-update sink): "
                        + drawState(first) + "; totem under the mouse = "
                        + (zone.totemAt(game.getMouse().getX(), game.getMouse().getY()) == first) + " (it still has "
                        + "time left, so it is still a target and shows its plate)");
            }
            if (first.isDead()) {
                note(String.format(java.util.Locale.ROOT, "AC5 run 1: gone at update %d = %.2f s (expiry at 8.0 +-0.1 = "
                                + "%b): expired %b, died %b; sink over at the same update = %b; %s", first.getAge(),
                        first.getAge() / 60.0, first.hasExpired() && Math.abs(first.getAge() / 60.0 - 8.0) <= 0.1,
                        first.hasExpired(), first.hasDied(), first.isSinkOver(), drawState(first)));
                removeMonsters();
                phase = 2;
                waitUntil = tick + 30;
            }
        }

        // Run 2: the same set-up again; the Drowned kill the totem.
        private void killedRun(Totem placed) {
            if (!pressed && tick >= waitUntil && canCast()) {
                pressed = true;
                addMonsters(5520);
                aimAt(SPOT);
                press();
                return;
            }
            if (placed != null && killed == null) {
                killed = placed;
                note("AC5 run 2: a totem put down among the same monsters: " + drawState(killed));
            }
            if (killed == null) {
                return;
            }
            if (diedTick < 0 && killed.isDead()) {
                diedTick = tick;
                // Seen at the end of the game update the killing blow landed in: the totem's clock has
                // ticked once since the blow (its age then was the sink start).
                note(String.format(java.util.Locale.ROOT, "AC5 run 2: the totem's life reached 0 in this update (died %b, "
                                + "expired %b; its age %d at the end of the update, %d when the blow landed): sink start "
                                + "= update %d, on the update its life reached 0 = %b, sink frame now %d; valid target "
                                + "during sink = %b; blows aimed %d, landed %d, damage taken %.1f; monsters: %s",
                        killed.hasDied(), killed.hasExpired(), killed.getAge(), killed.getAge() - 1,
                        killed.getSinkStart(), killed.getSinkStart() == killed.getAge() - 1, killed.currentFrame(),
                        player.getTotems().contains(killed),
                        killed.getBlowsAimed(), killed.getBlowsLanded(), killed.getDamageTaken(), targets()));
            }
            if (diedTick < 0) {
                return;
            }
            int after = tick - diedTick;
            if (!backNoted) {
                boolean allBack = true;
                for (Monster monster : monsters) {
                    allBack &= "player".equals(targetOf(monster));
                }
                if (allBack || after >= 30) {
                    backNoted = true;
                    note("AC5 run 2: " + after + " updates after the totem died: " + targets()
                            + "; all monsters back on the player within 30 updates = " + (allBack && after <= 30));
                }
            }
            if (killed.getAge() - killed.getSinkStart() == SINK_SHOT) {
                FrameCapture.request("f18_totem_life_cycle_killed_sink");
                note("AC5 shot f18_totem_life_cycle_killed_sink, " + after + " updates after it died: "
                        + drawState(killed) + "; valid target during sink = " + player.getTotems().contains(killed)
                        + ", totem under the mouse = " + (zone.totemAt(game.getMouse().getX(), game.getMouse().getY()) != null));
            }
            if (after == Totem.SINK_UPDATES + 2) {
                note("AC5 run 2: " + after + " updates after it died the sink is over = " + killed.isSinkOver()
                        + "; still in the sinking list = " + player.getSinkingTotems().contains(killed)
                        + "; totems drawn = " + zone.getCombat().getTotemsDrawn());
                removeMonsters();
                phase = 3;
                pressed = false;
            }
        }

        // Run 3: a totem, and once the cooldown is over a second one put down while the first sinks.
        private void twoTotems(Totem placed) {
            if (!pressed && canCast()) {
                pressed = true;
                aimAt(SPOT);
                press();
                return;
            }
            if (placed != null && old == null) {
                old = placed;
            } else if (placed != null && fresh == null) {
                fresh = placed;
                placeMouse(totemOnlyPoint(fresh));
                twoShotAt = tick + 6;
                note("AC6 the second totem is down: first " + drawState(old) + ", replaced (removed) = " + old.wasRemoved()
                        + "; second " + drawState(fresh));
            }
            if (old == null) {
                return;
            }
            // The second cast so that its totem comes a few updates into the first one's sink.
            int pressAge = old.getDurationUpdates() - Totem.SINK_UPDATES - CAST_UPDATES + 1;
            if (!secondPressed && fresh == null && old.getAge() >= pressAge && canCast()) {
                secondPressed = true;
                double[] spot = secondSpot();
                aimAt(spot);
                press();
                note(String.format(java.util.Locale.ROOT, "AC6 the second cast at the first totem's update %d, aimed %.0f "
                        + "px from it", old.getAge(), Math.hypot(turned(spot, turn)[0] - old.getFeetX(),
                        turned(spot, turn)[1] - old.getFeetY())));
            }
            if (tick == twoShotAt) {
                FrameCapture.request("f18_totem_two");
                note("AC6 shot f18_totem_two: first " + drawState(old) + "; second " + drawState(fresh));
            }
            if (twoShotAt >= 0 && tick == twoShotAt + 1) {
                note("AC6 totems drawn = " + zone.getCombat().getTotemsDrawn() + " (standing " + player.getTotems().size()
                        + ", sinking " + player.getSinkingTotems().size() + ")");
                finish();
            }
        }
    }

    // AC1, AC4: the three totem sheets on a plain background (the stand in its eight facings, then the
    // rise and the sink facing DOWN frame by frame), the Marauder's and Hillock's stand for scale.
    static class TotemSheets implements CaptureScenario {
        private static final String MARAUDER_IDLE = "poe/marauder/marauder_idle_unarmed";
        private static final String HILLOCK_IDLE = "poe/hillock/hillock_idle_unarmed";
        private static final java.awt.Color BACKGROUND = new java.awt.Color(22, 22, 26);
        private static final java.awt.Color GROUND = new java.awt.Color(90, 90, 100);
        private static final java.awt.Color LABEL = new java.awt.Color(200, 200, 200);
        private static final int MARGIN = 16;
        private static final int LABEL_HEIGHT = 28;
        // The real game's totem height over a character's, measured on a video frame (reference F6).
        private static final double REAL_RATIO = 100.0 / 139.0;
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            String[][] sheets = {{Totem.RISE_SHEET, "emerge"}, {Totem.IDLE_SHEET, "passive"}, {Totem.SINK_SHEET, "submerge"}};
            for (String[] sheet : sheets) {
                java.util.Properties settings = ActorSprite.loadSettings(sheet[0] + ".properties");
                ActorSprite sprite = new ActorSprite(sheet[0]);
                note(String.format(java.util.Locale.ROOT, "AC1 %s.png (clip \"%s\" of rig.ast): frame %d x %d, %d frames, "
                                + "anchor (feet) (%d, %d), updatesPerFrame %d, looping %s, plays %.2f s at its own speed; "
                                + "tallest above the feet in any facing %d px", sheet[0], sheet[1], sprite.getFrameWidth(),
                        sprite.getFrameHeight(), sprite.getFrameCount(), sprite.getAnchorX(), sprite.getAnchorY(),
                        sprite.getUpdatesPerFrame(), settings.getProperty("looping"), sprite.getDuration() / 60.0,
                        sprite.getTallestHeadHeight()));
            }
            note(String.format(java.util.Locale.ROOT, "AC1 the sink is played over its last %d updates: %.1f times as "
                    + "fast as the clip", Totem.SINK_UPDATES, Totem.sinkSpeedUp(new ActorSprite(Totem.SINK_SHEET))));
            chain();
            FrameCapture.save("f18_totem_sheets", picture());
            sizes();
        }

        private static void note(String text) {
            FrameCapture.note("f18_totem_sheets: " + text);
        }

        // Scope 1: the files from the monster's row to the model, each found in the install or not.
        private static void chain() {
            String[] lines = {
                    "T:monstervarieties r2344 Metadata/Monsters/Totems/TauntTotem: Name \"Totem\", ModelSizeMultiplier 100, "
                            + "AOFiles Metadata/Monsters/Totems/generic_totem/red.ao, ACTFiles "
                            + "Metadata/Monsters/Totems/generic_totem/totem_strength.act: found",
                    "metadata/monsters/totems/generic_totem/red.ao: found; ClientAnimationController skeleton "
                            + "\"Art/Models/Effects/totems/rig.ast\", SkinMesh skin \"Art/Models/Effects/totems/totem_red.sm\", "
                            + "AnimationController metadata \"Art/Models/Effects/totems/rig.amd\"",
                    "art/models/effects/totems/totem_red.sm: found; SkinnedMeshData rig_7b811481.smd, materials "
                            + "generic_eyes_glowc.mat, generic_eyes_flickerc.mat, woodgeneralcwoodns.mat (6 parts each), "
                            + "BoundingBox -27.3 -33.4 -131.1 26.1 33.3 0 (1.31 m tall)",
                    "art/models/effects/totems/rig_7b811481.smd: found; 18 parts: *_chunk_mesh1Shape (eye glow, additive), "
                            + "*_chunk_mesh2Shape (eye flicker, additive), *_chunkShape (wood): only the 6 wood parts rendered "
                            + "(the glow shells render as flat slabs over the wood)",
                    "art/models/effects/totems/rig.ast: found; version 8, 15 bones, 22 clips; used: emerge (rise), "
                            + "passive (stand), submerge (sink)",
                    "art/textures/misc/totems/woodgeneral_colour.dds (woodgeneralcwoodns.mat): found",
                    "metadata/monsters/totems/generic_totem/totem_strength.act: found; Idle = \"passive\", Emerge = "
                            + "\"emerge\", Death = \"submerge\", TakeHit = \"flinch\"",
                    "metadata/monsters/totems/totembase.ot: found; Actor basic_action = \"Emerge\" (the rise on spawn); "
                            + "metadata/monsters/totems/totem.ot: found; Life prevent_corpse_sinking = true",
                    "art/models/effects/totems/generic_totem/red/ (totem_red_effect.sm, rig_692cfc67.smd, rig.ast, "
                            + "rig.amd): found in the file list, but red.ao does not name it: not used"};
            for (String line : lines) {
                note("Scope 1 chain: " + line);
            }
        }

        // The stand facing each way and the two scale figures on one ground line; below, the rise and the
        // sink facing DOWN, frame by frame on their own ground lines (what is under a line is the part the
        // game hides in the sand, drawn faint here).
        private static java.awt.image.BufferedImage picture() {
            ActorSprite idle = new ActorSprite(Totem.IDLE_SHEET);
            ActorSprite rise = new ActorSprite(Totem.RISE_SHEET);
            ActorSprite sink = new ActorSprite(Totem.SINK_SHEET);
            ActorSprite marauder = new ActorSprite(MARAUDER_IDLE);
            ActorSprite hillock = new ActorSprite(HILLOCK_IDLE);
            int idleCell = idle.getFrameWidth() + 30;
            int frameCell = rise.getFrameWidth() + 8;
            int width = Math.max(MARGIN * 2 + 8 * idleCell + marauder.getFrameWidth() + hillock.getFrameWidth() + 40,
                    MARGIN * 2 + sink.getFrameCount() * frameCell);
            int topFeet = MARGIN + LABEL_HEIGHT + Math.max(idle.getAnchorY(), Math.max(marauder.getAnchorY(), hillock.getAnchorY()));
            int topBottom = topFeet + Math.max(idle.getFrameHeight() - idle.getAnchorY(),
                    Math.max(marauder.getFrameHeight() - marauder.getAnchorY(), hillock.getFrameHeight() - hillock.getAnchorY()));
            int riseFeet = topBottom + MARGIN + LABEL_HEIGHT + rise.getAnchorY();
            int riseBottom = riseFeet + rise.getFrameHeight() - rise.getAnchorY();
            int sinkFeet = riseBottom + MARGIN + LABEL_HEIGHT + sink.getAnchorY();
            int height = sinkFeet + sink.getFrameHeight() - sink.getAnchorY() + MARGIN + LABEL_HEIGHT;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(width, height,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, width, height, BACKGROUND);
            canvas.setFontSize(15);

            canvas.drawString(MARGIN, MARGIN + 16, "totem_idle (\"passive\") frame 0 in the 8 facings, then the Marauder "
                    + "and Hillock standing, for scale (1:1)", LABEL);
            canvas.drawRectangle(MARGIN, topFeet, width - 2 * MARGIN, 1, GROUND);
            int x = MARGIN + idleCell / 2;
            for (Engine.Facing facing : Engine.Facing.values()) {
                idle.drawAboveFeet(canvas, facing, 0, x, topFeet);
                canvas.drawString(x - canvas.getTextWidth(shortName(facing)) / 2, topBottom - 4, shortName(facing), LABEL);
                x += idleCell;
            }
            int marauderX = x - idleCell / 2 + 20 + marauder.getAnchorX();
            marauder.setFacing(Engine.Facing.DOWN);
            marauder.draw(canvas, marauderX, topFeet);
            canvas.drawString(marauderX - canvas.getTextWidth("Marauder") / 2, topBottom - 4, "Marauder", LABEL);
            int hillockX = marauderX + marauder.getFrameWidth() - marauder.getAnchorX() + 20 + hillock.getAnchorX();
            hillock.setFacing(Engine.Facing.DOWN);
            hillock.draw(canvas, hillockX, topFeet);
            canvas.drawString(hillockX - canvas.getTextWidth("Hillock") / 2, topBottom - 4, "Hillock", LABEL);

            row(canvas, rise, riseFeet, frameCell, width, "totem_rise (\"emerge\") facing DOWN, frames 0-"
                    + (rise.getFrameCount() - 1) + ", " + rise.getUpdatesPerFrame() + " updates each (faint: under the "
                    + "ground, not drawn in the game)");
            row(canvas, sink, sinkFeet, frameCell, width, "totem_sink (\"submerge\") facing DOWN, frames 0-"
                    + (sink.getFrameCount() - 1) + ", played over " + Totem.SINK_UPDATES + " updates (faint: under "
                    + "the ground)");
            graphics.dispose();
            return picture;
        }

        private static void row(Engine.Canvas canvas, ActorSprite sprite, int feetY, int cell, int width, String label) {
            canvas.drawString(MARGIN, feetY - sprite.getAnchorY() - 10, label, LABEL);
            int x = MARGIN + cell / 2;
            for (int frame = 0; frame < sprite.getFrameCount(); frame++) {
                // The whole frame faint, then the part above the ground as the game draws it.
                canvas.setOpacity(0.25f);
                sprite.drawFrame(canvas, Engine.Facing.DOWN, frame, x, feetY);
                canvas.resetOpacity();
                sprite.drawAboveFeet(canvas, Engine.Facing.DOWN, frame, x, feetY);
                x += cell;
            }
            canvas.drawRectangle(MARGIN, feetY, width - 2 * MARGIN, 1, GROUND);
        }

        private static String shortName(Engine.Facing facing) {
            return facing.name().replace("DOWN", "D").replace("UP", "U").replace("LEFT", "L").replace("RIGHT", "R")
                    .replace("_", "");
        }

        // AC4: the totem's height next to the Marauder's, and the real game's.
        private static void sizes() {
            int totem = new ActorSprite(Totem.IDLE_SHEET).getTallestHeadHeight();
            int marauder = new ActorSprite(MARAUDER_IDLE).getTallestHeadHeight();
            int hillock = new ActorSprite(HILLOCK_IDLE).getTallestHeadHeight();
            double ratio = totem / (double) marauder;
            note(String.format(java.util.Locale.ROOT, "AC4 heights above the feet (tallest frame, any facing): totem idle "
                            + "%d px, Marauder idle %d px, Hillock idle %d px; totem_vs_marauder_height_ratio = %.3f; the "
                            + "model is 1.31 m (totem_red.sm BoundingBox) at the pipeline's 80 px per metre and 45 degree "
                            + "camera, ModelSizeMultiplier 100 (x1.0)", totem, marauder, hillock, ratio));
            note(String.format(java.util.Locale.ROOT, "AC4 the real game (YouTube gqp5DnKj7wI at 0:05, a Decoy Totem "
                            + "with glowing eyes beside the player on a beach, 1920 x 1080): totem about 100 px (life bar "
                            + "to base), character about 139 px (head to boots), ratio %.3f; ours / real = %.3f (within 25 %% "
                            + "= %b)", REAL_RATIO, ratio / REAL_RATIO, Math.abs(ratio / REAL_RATIO - 1) <= 0.25));
        }
    }

    // AC7: two totems up (one standing, one sinking) among eight Drowned for 300 updates of frame times;
    // the sheets loaded before and after five more totems are put down.
    static class TotemFrameTime extends TotemScript {
        private int phase;
        private Totem old;
        private boolean pressed;
        private boolean secondPressed;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int updatesTwoDrawn;
        private int updatesSinkingDrawn;
        private int placedByHand;
        private boolean shot;

        @Override
        protected String name() {
            return "f18_totem_frame_time";
        }

        @Override
        protected void script() {
            setUpRun();
            then(20, () -> {
                double[] spot = turned(SPOT, turn);
                // One Drowned per direction around the spot, at the first open one of three distances.
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    for (double radius : new double[]{200, 150, 250}) {
                        double x = spot[0] + radius * Math.cos(angle);
                        double y = spot[1] + radius * 0.75 * Math.sin(angle);
                        if (zone.isOpenGround(x, y)) {
                            monsters.add(addWalker(new Monster(x, y, 5540 + i)));
                            break;
                        }
                    }
                }
                note("AC7 " + monsters.size() + " Drowned around the totem's spot (they walk and attack); sheets loaded: "
                        + sheetLine());
                phase = 1;
            });
            then(100000, () -> {
            });
        }

        // Loaded sprite sheets (plain + tinted), and whether the totem's three are among them.
        private String sheetLine() {
            java.awt.Color light = zone.getInstance().getMap().getAmbient();
            return String.format(java.util.Locale.ROOT, "%d (plain %d, tinted %d); the totem's rise/idle/sink in this "
                            + "zone's light loaded = %b/%b/%b", sheetCount(), ActorSprite.countSheets(false),
                    ActorSprite.countSheets(true), ActorSprite.isLoaded(ActorSprite.sheetKey(Totem.RISE_SHEET, light)),
                    ActorSprite.isLoaded(ActorSprite.sheetKey(Totem.IDLE_SHEET, light)),
                    ActorSprite.isLoaded(ActorSprite.sheetKey(Totem.SINK_SHEET, light)));
        }

        private static int sheetCount() {
            return ActorSprite.countSheets(false) + ActorSprite.countSheets(true);
        }

        @Override
        protected void onUpdate(Totem placed) {
            if (phase == 1) {
                if (!pressed && canCast()) {
                    pressed = true;
                    aimAt(SPOT);
                    press();
                }
                if (placed != null && old == null) {
                    old = placed;
                }
                // The second totem a few updates into the first one's sink (or as soon as the first is gone).
                int pressAge = GemType.TOTEM_DURATION_MILLIS * 60 / 1000 - Totem.SINK_UPDATES - CAST_UPDATES + 8;
                if (old != null && !secondPressed && (old.getAge() >= pressAge || old.isDead()) && canCast()) {
                    secondPressed = true;
                    aimAt(secondSpot());
                    press();
                }
                if (placed != null && placed != old) {
                    note("AC7 the second totem is down; the first: sinking = " + old.isSinking() + ", died " + old.hasDied()
                            + ", replaced " + old.wasRemoved() + "; measuring " + SAMPLE + " updates");
                    phase = 2;
                }
                return;
            }
            if (phase == 2) {
                frames.add(game.getLastFrameMillis());
                updatesTwoDrawn += zone.getCombat().getTotemsDrawn() >= 2 ? 1 : 0;
                updatesSinkingDrawn += player.getSinkingTotems().isEmpty() ? 0 : 1;
                // Test set-up: a sink lasts half a second, so a new totem is put down (Player.placeTotem,
                // replacing the standing one, which sinks) whenever none is sinking or none stands: one
                // standing and one sinking all through the measure.
                if (player.getSinkingTotems().isEmpty() || player.getTotems().isEmpty()) {
                    double[] at = turned(placedByHand % 2 == 0 ? secondSpot() : SPOT, turn);
                    player.placeTotem(decoy, at[0], at[1]);
                    placedByHand++;
                }
                if (!shot && frames.size() >= SAMPLE / 2 && zone.getCombat().getTotemsDrawn() >= 2) {
                    shot = true;
                    FrameCapture.request("f18_totem_frame_time");
                    note("AC7 shot f18_totem_frame_time at measured update " + frames.size() + ": totems drawn "
                            + zone.getCombat().getTotemsDrawn() + ", standing " + player.getTotems().size() + ", sinking "
                            + player.getSinkingTotems().size() + ", Drowned " + monsters.size());
                }
                if (frames.size() >= SAMPLE) {
                    note(frameTimeSummary("AC7 " + frames.size() + " updates, totems and eight Drowned", frames));
                    note(frameLimits("AC7 " + frames.size() + " updates", frames));
                    double total = 0;
                    double slowest = 0;
                    for (double each : frames) {
                        total += each;
                        slowest = Math.max(slowest, each);
                    }
                    note(String.format(java.util.Locale.ROOT, "AC7 average %.2f ms (< 16.7 = %b), slowest %.2f ms (<= 50 "
                                    + "= %b); updates with two totems drawn %d, with a sinking totem drawn %d, of %d; "
                                    + "totems put down by hand during it %d",
                            total / frames.size(), total / frames.size() < 16.7, slowest, slowest <= 50, updatesTwoDrawn,
                            updatesSinkingDrawn, frames.size(), placedByHand));
                    phase = 3;
                }
                return;
            }
            if (phase == 3) {
                int before = sheetCount();
                String beforeLine = sheetLine();
                for (int i = 0; i < 5; i++) {
                    double[] at = turned(new double[]{150 + 40 * i, 0}, turn);
                    player.placeTotem(decoy, at[0], at[1]);
                }
                int after = sheetCount();
                note("AC7 sheets loaded before five more totems: " + beforeLine);
                note("AC7 sheets loaded after five more totems (Player.placeTotem, each replacing the last): "
                        + sheetLine() + "; the same count = " + (before == after) + "; totems standing "
                        + player.getTotems().size() + ", sinking " + player.getSinkingTotems().size());
                phase = 4;
                finish();
            }
        }
    }
}
