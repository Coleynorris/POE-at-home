package scenarios;

import Exile.world.AreaInstance;
import Exile.world.Container;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Exile.world.ZoneMap;
import Exile.world.ZoneObjects;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 023-chests-barrels-ruthless:
// Chests and barrels can be opened or broken, and the Large Chest holds Ruthless Support.
public final class Spec023ChestsBarrelsRuthless {
    private Spec023ChestsBarrelsRuthless() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("barrel_break", BarrelBreak::new);
        registry.register("large_chest_open", LargeChestOpen::new);
        registry.register("ruthless_cost", RuthlessCost::new);
    }

    // Spec 023: barrels and chests. The beach barrel and the Large Chest of the instance, the
    // player placed near them, clicks through the zone's real click path.
    abstract static class ContainerScript extends NpcScript {
        // Open sand, away from the HUD and the windows.
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1500, 700);
        protected static final double[] SIDEWAYS = {180, 0, 200, 160, 340, 20, 220, 140, 320, 40, 270, 90};
        protected int exceptions;

        protected Container find(String id) {
            for (Container container : zone.getInstance().getContainers()) {
                if (container.getId().equals(id)) {
                    return container;
                }
            }
            throw new IllegalStateException("No " + id + " in the zone");
        }

        // The player stopped on open ground that far from the container's middle (its foot).
        protected void standNear(Container container, double distance) {
            for (double degrees : SIDEWAYS) {
                double angle = Math.toRadians(degrees);
                double x = container.getFootX() + Math.cos(angle) * distance;
                double y = container.getFootY() + Math.sin(angle) * distance;
                if (zone.isOpenGround(x, y)) {
                    placePlayer(x, y);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from " + container.getName());
        }

        // The middle of its picture on the screen.
        protected java.awt.Point onContainer(Container container) {
            return new java.awt.Point(zone.getCamera().toScreenX(container.getX() + container.getWidth() / 2.0),
                    zone.getCamera().toScreenY(container.getY() + container.getHeight() / 2.0));
        }

        protected String distances(Container container) {
            return String.format(java.util.Locale.ROOT, "%.1f px from its middle, %.1f px from its edge",
                    Math.hypot(container.getFootX() - player.getFeetX(), container.getFootY() - player.getFeetY()),
                    container.edgeDistance(player.getFeetX(), player.getFeetY()));
        }

        protected boolean blocksMiddle(Container container) {
            return !zone.isOpenGround(container.getFootX(), container.getFootY());
        }
    }

    // AC1, AC2, AC8: the beach barrel hit through the click path, 200 more built and broken,
    // then the frame times with 20 barrels and the Large Chest on the screen.
    static class BarrelBreak extends ContainerScript {
        private static final int BUILT = 200;
        private Container barrel;
        private boolean blockedBefore;
        private final java.util.List<Container> built = new java.util.ArrayList<>();
        private double testX;
        private double testY;

        @Override
        protected String name() {
            return "barrel_break";
        }

        @Override
        protected void script() {
            barrel = find(Container.BARREL_ID);
            then(1, () -> {
                FrameCapture.note("barrel_break: barrels in the instance = " + zone.getInstance().getContainers().stream()
                        .filter(c -> c.getKind() == Container.Kind.BARREL).count() + " (map sprites named barrel_*); "
                        + "this one " + barrel.getName() + " (" + barrel.getId() + ", T:chests r8) at ("
                        + barrel.getGroundX() + ", " + barrel.getGroundY() + "), state " + barrel.getState());
                standNear(barrel, 100);
                placeMouse(MOUSE_AWAY);
            });
            then(6, () -> {
                blockedBefore = blocksMiddle(barrel);
                FrameCapture.request("barrel_break_1");
                FrameCapture.note("barrel_break: AC1 shot 1: player at " + playerPlace() + ", " + distances(barrel)
                        + "; state " + barrel.getState() + "; blocks movement before = " + blockedBefore
                        + "; player reach " + f1(player.getReach()) + " px");
            });
            click(() -> onContainer(barrel));
            then(1, () -> {
                FrameCapture.note("barrel_break: clicked the barrel at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): swings so far " + zone.getCombat().getLog().getSwingCount());
                placeMouse(MOUSE_AWAY);
            });
            then(70, () -> {
            });
            then(1, () -> {
                FrameCapture.request("barrel_break_2");
                FrameCapture.note("barrel_break: AC1 shot 2: player at " + playerPlace() + "; state " + barrel.getState()
                        + "; barrel hits to break = " + barrel.getHitsTaken() + "; swings = " + zone.getCombat().getLog().getSwingCount());
                FrameCapture.note("barrel_break: AC1 blocks movement before = " + blockedBefore + ", blocks movement after = "
                        + blocksMiddle(barrel) + "; items dropped = " + barrel.getItemsDropped() + " ("
                        + Math.round(Container.BARREL_DROP_CHANCE * 100) + "% roll, spec 023 / W:Barrel, unverified)");
                ZoneMap map = zone.getInstance().getMap();
                testX = map.getSpawnX();
                testY = map.getSpawnY() - 600;
            });
            for (int round = 0; round < BUILT / 10; round++) {
                then(1, () -> buildAndBreak(10));
            }
            then(5, () -> {
            });
            then(1, this::noteDrops);
            then(1, this::surroundChest);
            then(30, () -> FrameCapture.request("barrel_break_frames"));
            measureFrames("300 updates with 20 barrels and the Large Chest on the screen");
            then(1, () -> FrameCapture.note("barrel_break: exceptions = " + exceptions));
        }

        // Barrels like the beach one, built far from the player, each broken at once by a hit
        // through the zone's damage path (in the update loop: a scenario step runs every update).
        private void buildAndBreak(int count) {
            ZoneObjects.BarrelSpot spot = ZoneObjects.load(zone.getInstance().getMap()).getBarrelSpots().get(0);
            for (int i = 0; i < count; i++) {
                try {
                    Container test = spot.at((int) testX, (int) testY).build();
                    zone.getInstance().addContainerNow(test);
                    built.add(test);
                    zone.strike(test, Damage.physical(10));
                } catch (RuntimeException e) {
                    exceptions++;
                    FrameCapture.note("barrel_break: exception " + e);
                }
            }
        }

        private void noteDrops() {
            int dropped = 0;
            int broken = 0;
            int hits = 0;
            for (Container test : built) {
                dropped += test.getItemsDropped();
                broken += test.getState() == Container.State.BROKEN ? 1 : 0;
                hits += test.getHitsTaken();
            }
            java.util.List<String> names = new java.util.ArrayList<>();
            for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                if (Math.hypot(item.x() - testX, item.y() - testY) < 120) {
                    names.add(item.item().getName());
                    zone.getInstance().removeGroundItemNow(item);
                }
            }
            zone.getInstance().removeContainersNowIf(built::contains);
            FrameCapture.note("barrel_break: AC2 " + built.size() + " barrels built and broken in the update loop: broken = "
                    + broken + ", hits = " + hits + ", items dropped = " + dropped + " (15..45 = " + (dropped >= 15
                    && dropped <= 45) + "; expected 30 at " + Math.round(Container.BARREL_DROP_CHANCE * 100)
                    + "%), ground items found there = " + names.size() + ", exceptions = " + exceptions);
            FrameCapture.note("barrel_break: AC2 dropped items: " + names);
        }

        // The player beside the Large Chest, 20 barrels around on open ground, all on the screen.
        private void surroundChest() {
            Container chest = find(Container.LARGE_CHEST_ID);
            standNear(chest, 230);
            ZoneObjects.BarrelSpot spot = ZoneObjects.load(zone.getInstance().getMap()).getBarrelSpots().get(0);
            Engine.Camera camera = zone.getCamera();
            int placed = 0;
            for (int row = 0; row < 8 && placed < 20; row++) {
                for (int column = 0; column < 10 && placed < 20; column++) {
                    double x = camera.getX() + 140 + column * 180;
                    double y = camera.getY() + 140 + row * 110;
                    boolean nearPeople = Math.hypot(x - player.getFeetX(), y - player.getFeetY()) < 160
                            || Math.hypot(x - chest.getFootX(), y - chest.getFootY()) < 180;
                    if (nearPeople || !zone.isOpenGround(x, y + 40) || !zone.isOpenGround(x, y - 40)) {
                        continue;
                    }
                    Container test = spot.at((int) x, (int) y).build();
                    zone.getInstance().addContainerNow(test);
                    placed++;
                }
            }
            placeMouse(MOUSE_AWAY);
            FrameCapture.note("barrel_break: AC8 player at " + playerPlace() + ", " + distances(chest) + " (the chest); "
                    + placed + " barrels placed on the screen, " + zone.getInstance().getContainers().size()
                    + " containers in the instance");
        }
    }

    // AC3-AC5: a new game; the Large Chest half way along the beach, the player 150 px from
    // it with the mouse over it; a click opens it; a second click; the Strand left and entered
    // again 2 minutes later (the cache's clock moved by hand); the gem picked up by its label.
    static class LargeChestOpen extends ContainerScript {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private Container chest;
        private AreaInstance first;
        private int openedAt = -1;
        private int roundTrip;
        private int wait;
        private String openNote;

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected String name() {
            return "large_chest_open";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (chest != null && openedAt < 0 && chest.getState() == Container.State.OPEN) {
                openedAt = updates;
                openNote = "large_chest_open: opened by the click path with the player at " + playerPlace() + ", "
                        + distances(chest) + " (open range " + ZoneScene.CHEST_OPEN_RANGE + " px from its edge)";
            }
        }

        @Override
        protected void script() {
            chest = find(Container.LARGE_CHEST_ID);
            then(1, () -> {
                java.util.List<double[]> route = zone.routeToExit();
                ZoneMap map = zone.getInstance().getMap();
                double share = ZoneScene.shareAlong(route, chest.getFootX(), chest.getFootY());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "large_chest_open: AC3 %s, id %s (T:chests r39), at (%d, %d); route spawn (%.0f, %.0f) -> exit "
                                + "(%.0f, %.0f), %d points; place along the beach route = %.3f (0.35..0.65 = %b); state = %s",
                        chest.getName(), chest.getId(), chest.getGroundX(), chest.getGroundY(), map.getSpawnX(),
                        map.getSpawnY(), map.getExitX(), map.getExitY(), route.size(), share, share >= 0.35 && share <= 0.65,
                        chest.getState()));
                standNear(chest, 150);
            });
            then(4, () -> placeMouse(onContainer(chest)));
            then(4, () -> {
                FrameCapture.request("large_chest_open_1");
                FrameCapture.note("large_chest_open: AC3 shot 1: player at " + playerPlace() + ", " + distances(chest)
                        + "; mouse at (" + game.getMouse().getX() + ", " + game.getMouse().getY() + ") over the chest = "
                        + (zone.containerAt(game.getMouse().getX(), game.getMouse().getY()) == chest) + ", label \""
                        + chest.getName() + "\" drawn at " + chest.labelBounds() + "; state = " + chest.getState()
                        + "; gems dropped = " + chest.getItemsDropped());
            });
            click(() -> onContainer(chest));
            then(1, () -> {
                FrameCapture.note("large_chest_open: clicked the chest: walking to it = " + (zone.getContainerTarget() == chest)
                        + ", state " + chest.getState());
                placeMouse(MOUSE_AWAY);
            });
            then(90, () -> {
            });
            then(1, () -> {
                FrameCapture.request("large_chest_open_2");
                FrameCapture.note(openNote == null ? "large_chest_open: never opened  <-- WRONG" : openNote);
                noteGem("AC4 shot 2");
            });
            click(() -> onContainer(chest));
            then(30, () -> placeMouse(MOUSE_AWAY));
            then(1, () -> FrameCapture.note("large_chest_open: AC5 clicked the open chest again: clickable = "
                    + chest.isClickable() + ", state = " + chest.getState() + ", gems dropped = " + chest.getItemsDropped()
                    + ", Ruthless Support gems on the ground = " + ruthlessOn(zone.getInstance()) + " -> chest opened twice = "
                    + (chest.getItemsDropped() == 1 && ruthlessOn(zone.getInstance()) == 1 ? "no second drop" : "SECOND DROP  <-- WRONG")));
            then(1, () -> {
                first = zone.getInstance();
                FrameCapture.note("large_chest_open: AC5 leaving the Strand (kept by the cache), the clock moved 2 minutes");
                game.leaveToBlankScreen();
                now[0] += 2 * MINUTE;
                roundTrip = 1;
            });
        }

        private static long ruthlessOn(AreaInstance instance) {
            return instance.getGroundItems().stream().filter(g -> g.item().getBase().getGem() == GemType.RUTHLESS).count();
        }

        private GroundItem ruthlessGem(AreaInstance instance) {
            for (GroundItem item : instance.getGroundItems()) {
                if (item.item().getBase().getGem() == GemType.RUTHLESS) {
                    return item;
                }
            }
            return null;
        }

        private void noteGem(String label) {
            GroundItem gem = ruthlessGem(zone.getInstance());
            if (gem == null) {
                FrameCapture.note("large_chest_open: " + label + " no Ruthless Support on the ground  <-- WRONG");
                return;
            }
            GemType type = gem.item().getBase().getGem();
            double distance = Math.hypot(gem.x() - chest.getFootX(), gem.y() - chest.getFootY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "large_chest_open: %s state = %s; gems dropped = %d; ground label \"%s\" at (%.0f, %.0f), %.0f px from "
                            + "the chest (within %.0f = %b); gem %s, support = %b, colour %s, cost multiplier %d, tags \"%s\" "
                            + "(T:skillgems r340, T:grantedeffects r8769, T:grantedeffectsperlevel r51130)",
                    label, chest.getState(), chest.getItemsDropped(), gem.item().getName(), gem.x(), gem.y(), distance,
                    ZoneScene.CHEST_DROP_REACH, distance <= ZoneScene.CHEST_DROP_REACH, type.getDisplayName(),
                    type.isSupport(), type.getColour(), type.getCostMultiplier(), type.tagLine()));
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (roundTrip == 0) {
                super.update(game, updatesInZone);
                return;
            }
            ZoneScene current = game.getCurrentZone();
            if (roundTrip == 1) {
                if (current == null && wait++ > 10) {
                    game.travelTo("1_1_1");
                    roundTrip = 2;
                }
                return;
            }
            if (current == null || updatesInZone < 5) {
                return;
            }
            AreaInstance instance = current.getInstance();
            Container again = null;
            for (Container container : instance.getContainers()) {
                if (container.getId().equals(Container.LARGE_CHEST_ID)) {
                    again = container;
                }
            }
            GroundItem gem = ruthlessGem(instance);
            if (updatesInZone == 5) {
                FrameCapture.note("large_chest_open: AC5 back after 2 min (fake clock): same instance = " + (instance == first)
                        + ", same chest = " + (again == chest) + ", state = " + (again == null ? "none" : again.getState())
                        + ", gems dropped = " + (again == null ? 0 : again.getItemsDropped()) + ", Ruthless Support on the ground = "
                        + ruthlessOn(instance) + ", chest clickable = " + (again != null && again.isClickable()));
            }
            if (updatesInZone == 10 && gem != null) {
                // A click on the gem's ground label (drawn 34 px above its spot, 30 px high).
                game.getMouse().placeAt(current.getCamera().toScreenX(gem.x()), current.getCamera().toScreenY(gem.y()) - 19);
                game.getMouse().setLeftPressed(true);
            }
            if (updatesInZone == 12) {
                game.getMouse().setLeftPressed(false);
            }
            if (updatesInZone == 14) {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            }
            if (updatesInZone == 90) {
                boolean inBag = false;
                for (Inventory.Placed placed : game.getPlayer().getInventory().getItems()) {
                    inBag |= placed.item().getBase().getGem() == GemType.RUTHLESS;
                }
                FrameCapture.note("large_chest_open: pick-up by a click on its label: player at ("
                        + Math.round(game.getPlayer().getFeetX()) + ", " + Math.round(game.getPlayer().getFeetY())
                        + "); Ruthless Support in the bag = " + inBag
                        + ", still on the ground = " + ruthlessOn(instance) + ", gems dropped by the chest = "
                        + (again == null ? 0 : again.getItemsDropped()) + "; exceptions = " + exceptions);
            }
            if (updatesInZone == 92) {
                game.stop();
            }
        }
    }

    // AC6, AC7: Heavy Strike in a club, alone then linked to Ruthless Support; Ruthless refused
    // by Fireball; 9 uses of the linked skill (its key) on a standing monster; unlinked; the
    // skill bar's tooltip of the linked skill.
    static class RuthlessCost extends ContainerScript {
        private Item club;
        private Item heavyStrike;
        private Item ruthless;
        private Monster dummy;
        private double standX;
        private double standY;
        private final java.util.List<Integer> blows = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "ruthless_cost";
        }

        private Skill skillOf(GemType type) {
            for (Skill skill : player.getSkills()) {
                if (skill.getType() == type) {
                    return skill;
                }
            }
            return null;
        }

        private int slotOf(GemType type) {
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                Skill skill = player.getSkillBar().skillIn(slot, player.getSkills());
                if (skill != null && skill.getType() == type) {
                    return slot;
                }
            }
            return -1;
        }

        @Override
        protected void script() {
            then(1, () -> {
                club = new Item(ItemBase.DRIFTWOOD_CLUB);
                club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
                heavyStrike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
                ruthless = ItemGenerator.gem(GemType.RUTHLESS);
                club.getSockets().get(0).setGem(heavyStrike);
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                player.refreshSkills();
                SkillStats alone = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC6 Heavy Strike alone in the club: mana cost %.1f exact, %d shown (T:grantedeffectsperlevel "
                                + "HeavyStrike level 1: 7)", alone.manaCost, alone.shownManaCost()));
                club.getSockets().get(1).setGem(ruthless);
                player.refreshSkills();
                Skill linked = skillOf(GemType.HEAVY_STRIKE);
                SkillStats stats = linked.computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC6 linked with Ruthless (sockets %s): supports \"%s\", mana cost %s exact, %d shown "
                                + "(7 x %d%% = 8.4, rounded to the nearest whole number with Math.round: the game's rule is "
                                + "unverified)", sockets(club), linked.describeSupports(), f1(stats.manaCost), stats.shownManaCost(),
                        GemType.RUTHLESS.getCostMultiplier()));
                // Fireball linked to a second Ruthless in a body armour (blue - red): Ruthless
                // doesn't support it.
                Item vest = new Item(ItemBase.PLATE_VEST);
                vest.setSockets(java.util.List.of(SocketColour.BLUE, SocketColour.RED), new boolean[]{true, false});
                vest.getSockets().get(0).setGem(ItemGenerator.gem(GemType.FIREBALL));
                vest.getSockets().get(1).setGem(ItemGenerator.gem(GemType.RUTHLESS));
                Item vestBefore = player.getEquipment().get(EquipmentSlot.BODY_ARMOUR);
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
                player.refreshSkills();
                Skill fireball = skillOf(GemType.FIREBALL);
                boolean refused = fireball != null && !fireball.hasSupport(GemType.RUTHLESS);
                FrameCapture.note("ruthless_cost: AC6 Fireball linked to Ruthless: supports \"" + (fireball == null ? "?"
                        : fireball.describeSupports()) + "\", cost " + (fireball == null ? "?" : f1(fireball.computeStats(player)
                        .manaCost)) + " (5 alone); link refused = " + refused + " (Ruthless supports tags "
                        + GemType.RUTHLESS.getTags() + ", Fireball has " + GemType.FIREBALL.getTags() + "); Ground Slam would be "
                        + "supported = " + GemType.RUTHLESS.supports(GemType.GROUND_SLAM.getTags()));
                player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                if (vestBefore != null) {
                    player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vestBefore);
                }
                player.refreshSkills();
                setStat(player, Stat.ACCURACY, 100000);
                standX = player.getFeetX();
                standY = player.getFeetY();
                Monster standing = new StandingMonster(player.getFeetX() + 90, player.getFeetY(), 23);
                dummy = placeBeside(zone, player, standing, 0, 90);
                dummy.setMaximumLife(100000);
                dummy.refillLife();
                SkillStats now = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: dummy %s at %.0f px, life %.0f, armour %.0f; Heavy Strike in slot %d (key %s), hit "
                                + "%.1f-%.1f, ruthless blow x%.2f = %.1f-%.1f (T:grantedeffectstatsetsperlevel r50739 "
                                + "support_ruthless_big_hit_damage_+%%_final = %d); accuracy raised so no use misses",
                        dummy.getName(), Math.hypot(dummy.getFeetX() - standX, dummy.getFeetY() - standY), dummy.getLife(),
                        dummy.getArmour(), slotOf(GemType.HEAVY_STRIKE), player.getSkillBar().getKeyName(
                                slotOf(GemType.HEAVY_STRIKE)), now.minPhysical, now.maxPhysical, 1 + GemType.RUTHLESS.getValue()
                                / 100, now.minPhysical * (1 + GemType.RUTHLESS.getValue() / 100), now.maxPhysical
                                * (1 + GemType.RUTHLESS.getValue() / 100), (int) GemType.RUTHLESS.getValue()));
            });
            for (int use = 1; use <= 9; use++) {
                int number = use;
                double[] before = new double[2];
                then(1, () -> {
                    player.respawn(standX, standY);
                    placeMouse(new java.awt.Point(zone.getCamera().toScreenX(dummy.getFeetX()),
                            zone.getCamera().toScreenY(dummy.getFeetY() - 40)));
                    before[0] = dummy.getLife();
                    before[1] = player.getMana();
                    pressKey(game, player.getSkillBar().getKey(slotOf(GemType.HEAVY_STRIKE)), true);
                });
                then(2, () -> {
                    // Two updates after the press: the use has started, its mana is spent.
                    before[1] -= player.getMana();
                    pressKey(game, player.getSkillBar().getKey(slotOf(GemType.HEAVY_STRIKE)), false);
                });
                then(75, () -> {
                });
                then(1, () -> {
                    if (player.wasLastUseRuthless()) {
                        blows.add(number);
                    }
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "ruthless_cost: use %d: counter %d, ruthless blow = %b, mana spent about %.1f (with 2 updates of "
                                    + "regeneration), dummy life lost %.1f",
                            number, player.getRuthlessUses(), player.wasLastUseRuthless(), before[1],
                            before[0] - dummy.getLife()));
                });
            }
            then(1, () -> {
                FrameCapture.note("ruthless_cost: AC7 uses that were ruthless blows: " + blows + " (expected [3, 6, 9] = "
                        + blows.equals(java.util.List.of(3, 6, 9)) + "); damage multiplier used "
                        + (1 + GemType.RUTHLESS.getValue() / 100) + " (T:grantedeffectstatsetsperlevel r50739, "
                        + "support_ruthless_big_hit_damage_+%_final = " + (int) GemType.RUTHLESS.getValue() + "); every "
                        + GemType.RUTHLESS_EVERY + " (T:grantedeffectstatsets r8757 support_ruthless_big_hit_max_count); ailment "
                        + "damage +" + GemType.RUTHLESS_AILMENT_DAMAGE + "% (r50739) and stun " + GemType.RUTHLESS_STUN_MILLIS
                        + " ms (r8757) only logged: no bleeding yet");
                FrameCapture.note("ruthless_cost: counter before unlink = " + player.getRuthlessUses());
                club.getSockets().get(1).setGem(null);
                player.refreshSkills();
                FrameCapture.note("ruthless_cost: AC7 Ruthless taken out of the club: counter after unlink = "
                        + player.getRuthlessUses() + "; Heavy Strike supports now \"" + skillOf(GemType.HEAVY_STRIKE)
                        .describeSupports() + "\", cost " + skillOf(GemType.HEAVY_STRIKE).computeStats(player).shownManaCost());
                club.getSockets().get(1).setGem(ruthless);
                player.refreshSkills();
                player.respawn(standX, standY);
                placeMouse(zone.getHud().skillSlotCentre(slotOf(GemType.HEAVY_STRIKE)));
            });
            then(4, () -> {
                SkillStats stats = skillOf(GemType.HEAVY_STRIKE).computeStats(player);
                FrameCapture.request("ruthless_cost");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ruthless_cost: AC7 shot: the mouse on skill slot %d (%s): tooltip of Heavy Strike linked to %s, "
                                + "\"Cost: %d Mana\" (exact %.1f); counter %d",
                        slotOf(GemType.HEAVY_STRIKE), player.getSkillBar().getKeyName(slotOf(GemType.HEAVY_STRIKE)),
                        skillOf(GemType.HEAVY_STRIKE).describeSupports(), stats.shownManaCost(), stats.manaCost,
                        player.getRuthlessUses()));
            });
        }
    }
}
