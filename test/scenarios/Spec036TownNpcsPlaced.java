package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Npc;
import Exile.actors.NpcSprite;
import Exile.ui.NpcTalkPanel;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.ui.QuestRewardWindow;
import Exile.combat.Skill;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.isWalkable;
import static scenarios.ScenarioSupport.pointAtWorld;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 036-town-npcs-placed:
// Nessa, Tarkleigh and Bestel stand in Lioneye's Watch and can be talked to.
public final class Spec036TownNpcsPlaced {
    private Spec036TownNpcsPlaced() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("town_npcs_placed", TownNpcsPlaced::new);
        registry.register("town_npc_talk", TownNpcTalk::new);
        registry.register("town_enemy_at_the_gate", TownEnemyAtTheGate::new);
    }

    // AC1, AC2, AC8, AC9: the three NPCs placed from the town's marks, two shots, the frame
    // times with all three on screen, and a second visit on the same instance.
    static class TownNpcsPlaced extends TownNpcScript {
        private final java.util.List<Double> buildFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> sample = new java.util.ArrayList<>();
        private AreaInstance town;
        private final java.util.Map<String, double[]> placed = new java.util.HashMap<>();
        private final java.util.Map<String, Npc> firstVisit = new java.util.HashMap<>();

        @Override
        protected String name() {
            return "town_npcs_placed";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("AC1 npcs in strand = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                gathering = buildFrames;
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            });
            then(1, () -> {
                gathering = null;
                double slowest = buildFrames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC9 building the town with its NPCs: %d game-thread frames from"
                                + " travelTo to 30 updates in, slowest %.2f ms (under 100 = %b); over 30 ms: %s",
                        buildFrames.size(), slowest, slowest < 100, slowFrames(buildFrames, 30)));
                town = zone.getInstance();
                ZoneMap map = town.getMap();
                double[] arrival = {player.getFeetX(), player.getFeetY()};
                note("AC1 npcs in town = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                for (String[] person : PEOPLE) {
                    Npc npc = npc(person[0]);
                    double[] mark = mark(map, person[1]);
                    double moved = Math.hypot(npc.getFeetX() - mark[0], npc.getFeetY() - mark[1]);
                    double shortfall = zone.routeShortfall(arrival[0], arrival[1], npc.getFeetX(), npc.getFeetY());
                    placed.put(person[0], new double[]{npc.getFeetX(), npc.getFeetY()});
                    firstVisit.put(person[0], npc);
                    java.awt.Rectangle label = npc.labelBounds();
                    int headTop = (int) Math.round(npc.getFeetY()) - npc.getHeadHeight();
                    note(String.format(java.util.Locale.ROOT, "AC1 %s: id %s, name \"%s\", mark %s (%.0f, %.0f), placed"
                                    + " (%.0f, %.0f), distance moved %.0f px (at most 100 = %b), walkable = %b (tile '%c', open"
                                    + " ground for the body %b), usesPlaceholder = %b; reachable = %b from the arrival point"
                                    + " (%.0f, %.0f): the route ends %.0f px from the feet (talking range %.0f)",
                            npc.getName(), npc.getId(), npc.getName(), person[1], mark[0], mark[1], npc.getFeetX(),
                            npc.getFeetY(), moved, moved <= 100, map.isWalkable(npc.getFeetX(), npc.getFeetY())
                                    && zone.isOpenGround(npc.getFeetX(), npc.getFeetY()),
                            map.tileAt(npc.getFeetX(), npc.getFeetY()), zone.isOpenGround(npc.getFeetX(), npc.getFeetY()),
                            npc.usesPlaceholder(), shortfall <= ZoneScene.TALK_RANGE, arrival[0], arrival[1], shortfall,
                            ZoneScene.TALK_RANGE));
                    note(String.format(java.util.Locale.ROOT, "AC2 %s: figure %s (own sheet %s), %d px from feet to head,"
                                    + " reach %.0f left / %.0f right; label \"%s\" y %d to %d, head top y %d: label above the"
                                    + " head and clear of the sprite = %b", npc.getName(),
                            npc.usesPlaceholder() ? "placeholder" : "own", NpcSprite.pathFor(npc.getId()),
                            npc.getHeadHeight(), npc.getReachLeft(), npc.getReachRight(), npc.getName(), label.y,
                            label.y + label.height, headTop, label.y + label.height <= headTop));
                }
                Npc nessa = npc(NESSA);
                Npc bestel = npc(BESTEL);
                Npc tarkleigh = npc(TARKLEIGH);
                double together = Math.hypot(nessa.getFeetX() - bestel.getFeetX(), nessa.getFeetY() - bestel.getFeetY());
                note(String.format(java.util.Locale.ROOT, "AC2 distance Nessa-Bestel = %.0f px (under 400 = %b);"
                                + " Tarkleigh-Nessa %.0f px, Tarkleigh-Bestel %.0f px (apart)", together, together < 400,
                        Math.hypot(tarkleigh.getFeetX() - nessa.getFeetX(), tarkleigh.getFeetY() - nessa.getFeetY()),
                        Math.hypot(tarkleigh.getFeetX() - bestel.getFeetX(), tarkleigh.getFeetY() - bestel.getFeetY())));
                // The camera on Nessa and Bestel: the player below the middle of the two.
                placeNear((nessa.getFeetX() + bestel.getFeetX()) / 2, Math.max(nessa.getFeetY(), bestel.getFeetY()) + 260);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(10, () -> {
                note("town_npcs_placed.png: player at " + feet() + ", camera (" + zone.getCamera().getX() + ", "
                        + zone.getCamera().getY() + "); Nessa on screen at " + onScreen(npc(NESSA)) + ", Bestel at "
                        + onScreen(npc(BESTEL)));
                FrameCapture.request("town_npcs_placed");
            });
            then(2, () -> {
                Npc tarkleigh = npc(TARKLEIGH);
                placeNear(tarkleigh.getFeetX() - 220, tarkleigh.getFeetY() + 200);
            });
            then(10, () -> {
                note("town_npcs_tarkleigh.png: player at " + feet() + "; Tarkleigh on screen at " + onScreen(npc(TARKLEIGH))
                        + ", Nessa at " + onScreen(npc(NESSA)) + ", Bestel at " + onScreen(npc(BESTEL)));
                FrameCapture.request("town_npcs_tarkleigh");
            });
            // AC9: the three on screen together (the player between Bestel and Tarkleigh).
            then(2, () -> {
                Npc nessa = npc(NESSA);
                Npc tarkleigh = npc(TARKLEIGH);
                placeNear((nessa.getFeetX() + tarkleigh.getFeetX()) / 2, (nessa.getFeetY() + tarkleigh.getFeetY()) / 2 + 150);
            });
            then(10, () -> {
                note("AC9 player at " + feet() + "; on screen: Nessa " + onScreen(npc(NESSA)) + ", Bestel "
                        + onScreen(npc(BESTEL)) + ", Tarkleigh " + onScreen(npc(TARKLEIGH)));
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC9 300 updates with the three NPCs on screen", frames));
                note(frameLimits("AC9 three NPCs on screen", frames));
                FrameCapture.request("town_npcs_all_three");
            });
            // AC8: away to the Strand (the town's Strand exit never leads back: the debug hook,
            // as town_rules does) and back.
            then(2, () -> game.travelTo(STRAND));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 10, () -> {
                note("AC8 on the Strand again: npcs in strand = " + zone.getNpcs().size() + " (" + npcIds() + ")");
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> {
                boolean samePlaces = true;
                boolean samePeople = true;
                for (String[] person : PEOPLE) {
                    Npc npc = npc(person[0]);
                    double[] before = placed.get(person[0]);
                    samePlaces &= npc.getFeetX() == before[0] && npc.getFeetY() == before[1];
                    samePeople &= npc == firstVisit.get(person[0]);
                }
                note("AC8 back in town: same instance = " + (zone.getInstance() == town) + ", npcs in town = "
                        + zone.getNpcs().size() + " (" + npcIds() + "), the same three NPCs = " + samePeople
                        + ", same positions = " + samePlaces);
            });
        }

        private String onScreen(Npc npc) {
            Engine.Camera camera = zone.getCamera();
            int x = camera.toScreenX(npc.getFeetX());
            int y = camera.toScreenY(npc.getFeetY());
            boolean inside = x >= 0 && x < Engine.Config.GAME_WIDTH && y - npc.getHeadHeight() >= 0
                    && y < Engine.Config.GAME_HEIGHT;
            return "(" + x + ", " + y + ") inside = " + inside;
        }
    }

    // AC3-AC5: a click on each NPC from 600 px walks the player up and opens the NPC's list;
    // the town's rules while talking (no skill use, the click talks, the ground still walks).
    // The testing kit: Heavy Strike on the skill bar (Q).
    static class TownNpcTalk extends TownNpcScript {
        private static final int OPEN_LIMIT = 600;
        private int clickedAt;
        private double manaBefore;
        private int refusedBefore;
        private int swingsBefore;
        private double beforeX;
        private double beforeY;

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        @Override
        protected String name() {
            return "town_npc_talk";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note("in "
                    + zone.getArea().getName() + ", npcs " + npcIds() + "; talking range " + ZoneScene.TALK_RANGE + " px"));
            talkTo(TARKLEIGH, "town_npc_talk", "AC3");
            talkTo(NESSA, "town_npc_talk_nessa", "AC4");
            talkTo(BESTEL, "town_npc_talk_bestel", "AC4");
            // AC5: Q (Heavy Strike) held with the mouse on Tarkleigh, then a click on him.
            then(5, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                standFrom(npc(TARKLEIGH), 400);
            });
            then(30, () -> {
                pointAtNpc(npc(TARKLEIGH));
                manaBefore = player.getMana();
                refusedBefore = zone.getCombat().getLog().getRefusedInTown();
                swingsBefore = zone.getCombat().getLog().getSwingCount();
                note("AC5 skill on Q: " + describeQ() + "; mouse on " + hovered() + ", mana " + Math.round(manaBefore));
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> {
                int refused = zone.getCombat().getLog().getRefusedInTown() - refusedBefore;
                boolean used = player.getMana() < manaBefore || zone.getCombat().getLog().getSwingCount() > swingsBefore;
                note(String.format(java.util.Locale.ROOT, "AC5 Q held 30 updates over Tarkleigh: skill use in town = %s"
                                + " (refused updates %d), mana %.1f -> %.1f (unchanged = %b), talk panel open = %b",
                        used ? "allowed" : refused > 0 ? "refused" : "nothing happened", refused, manaBefore,
                        player.getMana(), player.getMana() == manaBefore, zone.getTalkPanel().isOpen()));
                pointAtNpc(npc(TARKLEIGH));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > OPEN_LIMIT, 1, () -> {
                int refused = zone.getCombat().getLog().getRefusedInTown() - refusedBefore;
                boolean used = player.getMana() < manaBefore || zone.getCombat().getLog().getSwingCount() > swingsBefore;
                note(String.format(java.util.Locale.ROOT, "AC5 left click on Tarkleigh: skill use in town = %s, mana %.1f ->"
                                + " %.1f (unchanged = %b), plain swings %d; talk panel open = %b, npc = %s, after %d"
                                + " updates, distance %.1f px", used ? "allowed" : "refused", manaBefore, player.getMana(),
                        player.getMana() == manaBefore, zone.getCombat().getLog().getSwingCount() - swingsBefore, zone.getTalkPanel().isOpen(),
                        zone.getTalkPanel().getNpc() == null ? "none" : zone.getTalkPanel().getNpc().getName(),
                        updates - clickedAt, zone.distanceTo(npc(TARKLEIGH))));
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(5, () -> {
                note("Escape: talk panel open = " + zone.getTalkPanel().isOpen());
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                // Open ground on the side away from Tarkleigh.
                double side = player.getFeetX() < npc(TARKLEIGH).getFeetX() ? -1 : 1;
                double x = beforeX + side * 250;
                double y = beforeY + 60;
                pointAtWorld(x, y);
                note("AC5 click on open ground at (" + Math.round(x) + ", " + Math.round(y) + "): open ground = "
                        + zone.isOpenGround(x, y) + ", NPC under the mouse = " + hovered());
                game.getMouse().setLeftPressed(true);
            });
            then(60, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC5 a click on open ground in town: moved = %b (%.0f px), talk"
                        + " panel open = %b", moved > 20, moved, zone.getTalkPanel().isOpen()));
            });
        }

        private String describeQ() {
            Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
            return skill == null ? "none" : skill.getGem().getName() + " (key " + player.getSkillBar().getKeyName(0) + ")";
        }

        // 600 px from the NPC, the mouse on him (the hover), a click, the walk, the list.
        private void talkTo(String id, String shot, String criterion) {
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                standFrom(npc(id), 600);
            });
            then(5, () -> pointAtNpc(npc(id)));
            then(2, () -> {
                Npc npc = npc(id);
                note(String.format(java.util.Locale.ROOT, "%s hover: mouse (%d, %d) on %s's body: hovered = %s (label"
                                + " drawn brighter: white text on a lighter plate with a white rim)", criterion,
                        game.getMouse().getX(), game.getMouse().getY(), npc.getName(), hovered()));
                if (TARKLEIGH.equals(id)) {
                    FrameCapture.request("town_npc_hover");
                }
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "%s click on %s from %.0f px", criterion, npc(id).getName(),
                        zone.distanceTo(npc(id))));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > OPEN_LIMIT, 1, () -> {
                Npc npc = npc(id);
                NpcTalkPanel talk = zone.getTalkPanel();
                double distance = zone.distanceTo(npc);
                note(String.format(java.util.Locale.ROOT, "%s %s: list opened after %d updates (at most %d = %b), distance"
                                + " when it opened %.1f px (at most TALK_RANGE %.0f = %b), talk panel open = %b, npc = %s,"
                                + " list title \"%s\", visible options: %s; the data's rows (NpcTalk) now: %s",
                        criterion, npc.getName(), updates - clickedAt, OPEN_LIMIT, updates - clickedAt <= OPEN_LIMIT,
                        distance, ZoneScene.TALK_RANGE, distance <= ZoneScene.TALK_RANGE, talk.isOpen(),
                        talk.getNpc() == null ? "none" : talk.getNpc().getName(),
                        talk.getList() == null ? "-" : talk.getList().getName(), options(), dataOptions(id)));
                if (TARKLEIGH.equals(id)) {
                    note("AC3 Tarkleigh's list: \"Introduction\" shown = " + options().contains("Introduction")
                            + ", \"Hillock Reward\" shown = " + options().contains("Hillock Reward") + " (Hillock alive: "
                            + PlayerCombat.KILLED_HILLOCK + " = " + game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK) + ")");
                }
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(2, () -> {
                note(shot + ".png: player at " + feet() + ", " + Math.round(zone.distanceTo(npc(id))) + " px from "
                        + npc(id).getName());
                FrameCapture.request(shot);
            });
            then(1, () -> game.getGamePad().press(KeyEvent.VK_ESCAPE));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> note("Escape: talk panel open = " + zone.getTalkPanel().isOpen()));
        }
    }

    // AC6, AC7: "Enemy at the Gate" from end to end: Hillock seen and killed on the Strand, the
    // gate to the town, Tarkleigh's reward, a gem taken, the journal reading "Quest Complete".
    static class TownEnemyAtTheGate extends TownNpcScript {
        private int clickedAt;
        private int gemsBefore;

        @Override
        protected String name() {
            return "town_enemy_at_the_gate";
        }

        // The quest tracker's banners (one per new quest state, QuestTracker.BANNER_SECONDS each)
        // queue up when the steps come fast: the shots wait until they are gone, as they would
        // be after a few seconds of play, so no banner lies over the windows.
        private void waitForBanners() {
            thenWhen(() -> zone.getQuestTracker().getBanner() == null && zone.getQuestTracker().getQueued() == 0, 2,
                    () -> note("the quest tracker's banners are gone"));
        }

        private String flags() {
            QuestFlags flags = game.getQuestFlags();
            return ZoneScene.SEEN_HILLOCK + " " + flags.has(ZoneScene.SEEN_HILLOCK) + ", " + PlayerCombat.KILLED_HILLOCK + " "
                    + flags.has(PlayerCombat.KILLED_HILLOCK) + ", " + QuestFlags.visitedFlag(TOWN) + " "
                    + flags.has(QuestFlags.visitedFlag(TOWN)) + ", a1q1-QuestRewardTaken "
                    + flags.has("a1q1-QuestRewardTaken");
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("step 0 start on " + game.getCurrentAreaId() + ": flags " + flags() + "; " + journal()
                        + "; Tarkleigh's rows by the data: " + dataOptions(TARKLEIGH));
                // About 1200 px from Hillock (within the 1400 px of a1q1-SeenHillock).
                placeNear(hillock.getFeetX() - 1200, hillock.getFeetY() + 100);
                note(String.format(java.util.Locale.ROOT, "player %.0f px from Hillock (seen within %.0f)",
                        Math.hypot(hillock.getFeetX() - player.getFeetX(), hillock.getFeetY() - player.getFeetY()),
                        ZoneScene.SEEN_HILLOCK_RANGE));
            });
            thenWhen(() -> game.getQuestFlags().has(ZoneScene.SEEN_HILLOCK), 1, () -> note("step 1 Hillock seen (in the"
                    + " Strand): flags " + flags() + "; " + journal()));
            then(1, this::killHillock);
            then(5, () -> note("step 2 Hillock killed: dead = " + hillock.isDead() + ", flags " + flags() + "; " + journal()
                    + "; Tarkleigh's rows by the data before the town visit: " + dataOptions(TARKLEIGH)
                    + " (T:npctalk r25 \"Hillock Reward\" needs only a1q1-KilledHillock; Tarkleigh stands in the town, so"
                    + " his list can only be opened after the visit)"));
            then(40, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("the gate to the town");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note("step 3 entered the town"
                    + " through the exit: area " + game.getCurrentAreaId() + ", flags " + flags() + "; " + journal()));
            waitForBanners();
            then(1, () -> {
                standFrom(npc(TARKLEIGH), 400);
                pointAtNpc(npc(TARKLEIGH));
                clickedAt = updates;
            });
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null || updates - clickedAt > 600, 1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("step 4 talking to Tarkleigh: list open = " + (zone.getTalkPanel().getList() != null) + " after "
                        + (updates - clickedAt) + " updates, " + Math.round(zone.distanceTo(npc(TARKLEIGH))) + " px; options "
                        + options() + "; \"Hillock Reward\" present = " + options().contains("Hillock Reward") + "; flags "
                        + flags() + "; " + journal());
            });
            then(2, () -> {
                NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Hillock Reward");
                game.getMouse().placeAt(row.bounds().x + row.bounds().width / 2, row.bounds().y + row.bounds().height / 2);
            });
            click();
            then(3, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                QuestRewardWindow window = zone.getTalkPanel().getReward();
                StringBuilder cells = new StringBuilder();
                if (window != null) {
                    for (QuestRewardWindow.Cell cell : window.getCells()) {
                        cells.append(cells.length() == 0 ? "" : ", ").append(cell.getName())
                                .append(cell.isAvailable() ? "" : " (not built)");
                    }
                }
                note("step 5 \"Hillock Reward\" chosen: reward window open = " + (window != null) + (window == null ? ""
                        : " \"" + window.getWindowTitle() + "\" offer " + window.getOffer().getId() + ", items " + cells)
                        + "; flags " + flags() + "; " + journal());
            });
            then(2, () -> {
                QuestRewardWindow window = zone.getTalkPanel().getReward();
                // Molten Strike (the second cell, T:questrewards r14); on it for the shot.
                java.awt.Rectangle slot = window.getCells().get(1).slotBounds();
                game.getMouse().placeAt(slot.x + slot.width / 2, slot.y + slot.height / 2);
                gemsBefore = gemCount();
            });
            then(2, () -> FrameCapture.request("town_enemy_at_the_gate"));
            click();
            then(10, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("step 6 took a gem: inventory gems " + gemsBefore + " -> " + gemCount() + " (+1 = "
                        + (gemCount() == gemsBefore + 1) + "); reward window open = "
                        + (zone.getTalkPanel().getReward() != null) + "; flags " + flags() + "; " + journal());
                note("step 7 flag a1q1-QuestRewardTaken set = " + game.getQuestFlags().has("a1q1-QuestRewardTaken")
                        + "; Tarkleigh's rows now: " + dataOptions(TARKLEIGH));
                zone.getTalkPanel().close();
            });
            // The tracker's "Quest Complete" banner shows for a while; then the journal (U).
            waitForBanners();
            then(2, () -> pressKey(game, KeyEvent.VK_U, true));
            then(3, () -> pressKey(game, KeyEvent.VK_U, false));
            then(5, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(game.getQuestFlags());
                boolean equal = state != null && state.row() == 0
                        && "Quest Complete - You have killed Hillock and received a reward from Tarkleigh.".equals(state.text());
                note("step 8 journal open = " + zone.getJournalPanel().isOpen() + "; " + journal()
                        + "; equals T:queststates r0 word for word = " + equal);
                FrameCapture.request("town_enemy_at_the_gate_journal");
                note("enemy at the gate = " + (equal && game.getQuestFlags().has("a1q1-QuestRewardTaken")
                        ? "complete" : "NOT complete  <-- WRONG"));
            });
        }
    }
}
