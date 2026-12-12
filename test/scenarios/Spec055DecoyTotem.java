package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.items.QuestRewards;
import Exile.combat.Requirements;
import Exile.actors.SandSpitter;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.combat.SkillCooldowns;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.combat.Stat;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 055-decoy-totem:
// Decoy Totem puts a totem on the ground that monsters attack instead of you.
public final class Spec055DecoyTotem {
    private Spec055DecoyTotem() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("decoy_totem_numbers", DecoyTotemNumbers::new);
        registry.register("decoy_totem_use", DecoyTotemUse::new);
    }

    // AC1, AC2, AC4, AC6 (the 200 rolls), AC8 and Scope 7 on players made for the numbers, then the
    // tooltip at gem levels 1 and 2 (AC9).
    static class DecoyTotemNumbers extends DecoyScript {
        private static final int[] MANA = {9, 10, 10, 12};
        private static final int[] PLAYER_LEVELS = {4, 6, 9, 12};
        private static final int[] LIFE_BONUS = {0, 4, 8, 12};

        @Override
        protected String name() {
            return "decoy_totem_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                levels();
                lifeRule();
                reward();
                cooldownTiming();
                attackRolls();
                levelAndManaChecks();
            });
            then(1, () -> {
                put(decoy, 3, 1);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> placeMouse(panel.cellCentre(3, 1)));
            then(3, () -> shoot("decoy_totem_tooltip"));
            then(1, () -> decoy.setGemLevelAndExperience(2, GemLevels.experienceFor(GemType.DECOY_TOTEM, 2)));
            then(3, () -> shoot("decoy_totem_tooltip_l2"));
            then(1, () -> {
                decoy.setGemLevelAndExperience(1, 0);
                bag.remove(decoy);
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
        }

        private void levels() {
            GemType type = GemType.DECOY_TOTEM;
            note("AC1 Decoy Totem: tags \"" + type.tagLine() + "\" (T:gemeffects r288 GemTags totem, strength, "
                    + "grants_active_skill, spell, area; Duration and Cooldown from the spec; the attribute tag Strength "
                    + "is not on any gem's tag line here, its red colour shows it), colour " + type.getColour()
                    + ", experience type " + GemLevels.experienceType(type) + " (T:skillgems r161 GemProgression4), last "
                    + "level " + GemLevels.lastLevel(type) + ", gem picture poe/gems/" + type.getPicture()
                    + ".png (Art/2DItems/Gems/DecoyTotem.dds), skill picture poe/skills/" + type.getPicture()
                    + ".png (Art/2DArt/SkillIcons/taunttotem.dds), summons a totem = " + type.summonsTotem()
                    + ", instant = " + type.isInstant());
            for (int level = 1; level <= 4; level++) {
                int i = level - 1;
                boolean equal = type.getManaCost(level) == MANA[i] && type.getCooldownMillis(level) == 4000
                        && type.getPlayerLevelFor(level) == PLAYER_LEVELS[i] && type.getTotemLifeBonus(level) == LIFE_BONUS[i]
                        && type.getCooldownGroup(level) == 36 && GemLevels.cooldown(type, level).storedUses() == 1
                        && type.getAttackSpeedChange(level) == 0;
                note(String.format(java.util.Locale.ROOT, "AC1 level %d: mana cost %d / cooldown %d ms / player level %d "
                                + "/ totem life bonus %d%% (expected %d / 4000 / %d / %d), cooldown group %d, stored uses %d, "
                                + "attack speed change %.0f: equal = %b (T:grantedeffectsperlevel r%d, "
                                + "T:grantedeffectstatsetsperlevel r%d totem_life_+%%)",
                        level, type.getManaCost(level), type.getCooldownMillis(level), type.getPlayerLevelFor(level),
                        type.getTotemLifeBonus(level), MANA[i], PLAYER_LEVELS[i], LIFE_BONUS[i], type.getCooldownGroup(level),
                        GemLevels.cooldown(type, level).storedUses(), type.getAttackSpeedChange(level), equal,
                        20117 + level, 19960 + level));
            }
            Skill skill = new ActiveSkill(decoy);
            SkillStats stats = skill.computeStats(player);
            note(String.format(java.util.Locale.ROOT, "AC1 duration %d ms (%d updates; T:grantedeffectstatsets r2206 "
                            + "base_totem_duration), cast time %.0f ms (T:grantedeffects r2197 CastTime 1000; uses per "
                            + "second %.3f with the player's cast speed), range %d units (base_totem_range) = %.0f px at "
                            + "%.1f px per unit (unverified scale), cooldown group %d; taunt radius %.0f px (30 units, "
                            + "unverified); damage %.0f-%.0f (base_deal_no_damage); supported by Added Fire Damage = %b",
                    GemType.TOTEM_DURATION_MILLIS, TOTEM_UPDATES, type.getCastTime() * 1000, stats.usesPerSecond,
                    GemType.TOTEM_RANGE_UNITS, Totem.PLACEMENT_RANGE, Player.PIXELS_PER_UNIT, type.getCooldownGroup(1),
                    Totem.TAUNT_RADIUS, stats.minPhysical + stats.minFire, stats.maxPhysical + stats.maxFire,
                    GemType.ADDED_FIRE_DAMAGE.supports(type.getTags())));
        }

        // AC2: the totem's life for a level 4 player with a level 1 gem and a level 10 player with a
        // level 4 gem, by the formula and on a totem placed by such a player.
        private void lifeRule() {
            int[][] cases = {{4, 1}, {10, 4}};
            for (int[] c : cases) {
                int playerLevel = c[0];
                int gemLevel = c[1];
                int bonus = GemType.DECOY_TOTEM.getTotemLifeBonus(gemLevel);
                Item gem = ItemGenerator.gem(GemType.DECOY_TOTEM);
                gem.setGemLevelAndExperience(gemLevel, GemLevels.experienceFor(GemType.DECOY_TOTEM, gemLevel));
                Player who = totemPlayer(gem, playerLevel);
                Totem placed = who.placeTotem(gem, 0, 0);
                note(String.format(java.util.Locale.ROOT, "AC2 player level %d, gem level %d: monster life of level %d "
                                + "%.0f (T:defaultmonsterstats MonsterLife) x %.2f (T:monstervarieties r2344 TauntTotem "
                                + "LifeMultiplier 120) x (1 + %d / 100) = %.2f -> %.0f; a totem this player places has "
                                + "%.0f life (totem level %d, bonus %d%%)", playerLevel, gemLevel, playerLevel,
                        Totem.monsterLife(playerLevel), Totem.LIFE_MULTIPLIER, bonus,
                        Totem.exactLifeFor(playerLevel, bonus), Totem.lifeFor(playerLevel, bonus), placed.getMaximumLife(),
                        placed.getLevel(), placed.getLifeBonus()));
            }
            note("AC2 expected 36 x 1.20 = 43.2 -> 43 and 78 x 1.20 x 1.12 = 104.8 -> 105: equal = "
                    + (Totem.lifeFor(4, 0) == 43 && Totem.lifeFor(10, 12) == 105) + " (the totem's level is the player's "
                    + "level when cast: reference F3, unverified)");
        }

        // Scope 7: the gem the reward window of Breaking Some Eggs gives the Marauder.
        private void reward() {
            QuestRewards.Offer offer = QuestRewards.get().offer("a1q4");
            for (QuestRewards.Offered offered : offer.itemsFor(CharacterClass.MARAUDER)) {
                Item item = offered.makeItem();
                note("Scope 7 reward a1q4 (T:questrewards r" + offered.reward().row() + "): " + offered.name()
                        + ", built = " + offered.isBuilt() + (item == null ? "" : ", gem " + item.getName() + " level "
                        + item.getGemLevel() + ", picture poe/" + item.getBase().getPicture() + ".png"));
                if (offered.gem() == GemType.DECOY_TOTEM) {
                    Player who = totemPlayer(item, 4);
                    who.getSkillBar().refresh(who.getSkills());
                    int slot = -1;
                    for (int s = 0; s < SkillBar.SLOTS; s++) {
                        Skill skill = who.getSkillBar().skillIn(s, who.getSkills());
                        if (skill != null && skill.getGem() == item) {
                            slot = s;
                        }
                    }
                    note("Scope 7 the reward gem socketed in a Plate Vest: skill made = " + (skillOfGem(who, item) != null)
                            + ", on the skill bar in slot " + slot + ", enabled at player level 4 = "
                            + who.isGemEnabled(item) + ", use -> " + use(who, item));
                }
            }
        }

        // AC4: the cooldown with the updates ticked here. The totem is put down by hand where
        // ZoneScene would at the end of the cast.
        private void cooldownTiming() {
            Item gem = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Player who = totemPlayer(gem, 4);
            double before = who.getMana();
            Player.SkillUse first = use(who, gem);
            Totem firstTotem = who.placeTotem(gem, 100, 0);
            note(String.format(java.util.Locale.ROOT, "AC4 update 0: use -> %s, used = %b, mana spent %.0f, cooldown %d "
                            + "updates; totems alive %d", first, first == Player.SkillUse.USED, before - who.getMana(),
                    who.getCooldowns().getCooldown(gem).remaining(), who.getTotems().size()));
            int ready = -1;
            for (int update = 1; update <= 300; update++) {
                who.update();
                if (update == 120) {
                    double mana = who.getMana();
                    Player.SkillUse second = use(who, gem);
                    note(String.format(java.util.Locale.ROOT, "AC4 update 120: use -> %s, used = %b, mana %.2f -> %.2f "
                                    + "(unchanged = %b), message \"%s\", sweep cover %.3f, seconds shown %s",
                            second, second == Player.SkillUse.USED, mana, who.getMana(), mana == who.getMana(),
                            second == Player.SkillUse.ON_COOLDOWN ? SkillCooldowns.ON_COOLDOWN : "-", who.getCooldowns().cooldownShare(gem),
                            f1(who.getCooldowns().cooldownSecondsLeft(gem))));
                }
                if (ready < 0 && !who.getCooldowns().isOnCooldown(gem)) {
                    ready = update;
                    note("AC4 ready at update " + ready + " (240 +-2 = " + (Math.abs(ready - 240) <= 2) + ")");
                }
                if (update == 241) {
                    double mana = who.getMana();
                    Player.SkillUse again = use(who, gem);
                    Totem secondTotem = again == Player.SkillUse.USED ? who.placeTotem(gem, 200, 0) : null;
                    note(String.format(java.util.Locale.ROOT, "AC4 update 241: use -> %s, used = %b, mana spent %.0f; "
                                    + "first totem %s; second totem %s; totems alive = %d (limit %d)", again,
                            again == Player.SkillUse.USED, mana - who.getMana(), totemState(firstTotem),
                            totemState(secondTotem), who.getTotems().size(), Player.TOTEM_LIMIT));
                    break;
                }
            }
        }

        // AC6: 200 attack rolls of a Drowned on a totem (the rule its blows use), next to 200 on a
        // player with evasion.
        private void attackRolls() {
            Monster drowned = new Monster(0, 0, 5501);
            Totem totem = new Totem(player, 0, 0, 4, 0, GemType.TOTEM_DURATION_MILLIS);
            int misses = 0;
            for (int i = 0; i < 200; i++) {
                misses += drowned.attackLands(totem) ? 0 : 1;
            }
            Player evader = totemPlayer(ItemGenerator.gem(GemType.DECOY_TOTEM), 4);
            setStat(evader, Stat.EVASION, 2000);
            int playerMisses = 0;
            for (int i = 0; i < 200; i++) {
                playerMisses += drowned.attackLands(evader) ? 0 : 1;
            }
            note(String.format(java.util.Locale.ROOT, "AC6 200 Drowned attack rolls (Monster.attackLands, used by its "
                            + "blows) on a totem (can evade = %b, evasion %.0f): misses = %d; the same 200 rolls on a player "
                            + "with %.0f evasion: misses = %d (the rule is the totem's, not luck)", totem.canEvade(),
                    totem.getEvasion(), misses, evader.getEvasion(), playerMisses));
        }

        // AC8: the level requirement (4) and the mana.
        private void levelAndManaChecks() {
            Item gem = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Player who = totemPlayer(gem, 3);
            double mana = who.getMana();
            Player.SkillUse low = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC8 level too low: player level %d, the gem needs %d (unmet: %s): "
                            + "use -> %s, refused = %b, mana spent %.0f, totems %d", who.getLevel(),
                    GemType.DECOY_TOTEM.getPlayerLevelFor(1), Requirements.of(gem).unmet(who), low,
                    low != Player.SkillUse.USED, mana - who.getMana(), who.getTotems().size()));
            who.setLevel(4);
            mana = who.getMana();
            Player.SkillUse enough = use(who, gem);
            note(String.format(java.util.Locale.ROOT, "AC8 the same player at level 4: use -> %s, used = %b, mana spent %.0f",
                    enough, enough == Player.SkillUse.USED, mana - who.getMana()));
            Item poorGem = ItemGenerator.gem(GemType.DECOY_TOTEM);
            Player poor = totemPlayer(poorGem, 4);
            poor.spendMana(poor.getMana() - 8);
            mana = poor.getMana();
            Player.SkillUse broke = use(poor, poorGem);
            note(String.format(java.util.Locale.ROOT, "AC8 not enough mana (%.0f left of 9): use -> %s, refused = %b, mana "
                            + "after %.0f, on cooldown %b, totems placed %d (nothing placed: ZoneScene puts a totem only "
                            + "after a use)", mana, broke, broke != Player.SkillUse.USED, poor.getMana(),
                    poor.getCooldowns().isOnCooldown(poorGem), poor.getTotems().size()));
        }

        private void shoot(String shot) {
            FrameCapture.request(shot);
            note("AC9 " + shot + ": " + gem(decoy) + ", player level " + player.getLevel() + ", mouse on the gem = "
                    + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == decoy) + "; tooltip lines: "
                    + ItemTooltip.textOf(decoy, player) + "; red lines: " + ItemTooltip.warningsOf(decoy, player));
        }
    }

    // AC3, AC5-AC7, AC10, AC11 in The Twilight Strand: Decoy Totem next to Heavy Strike on the skill
    // bar, four Drowned and a Sand Spitter; then a use at the range limit (left alone until it
    // expires), a use on rock, a totem beside standing Drowned, and three uses among eight Drowned.
    static class DecoyTotemUse extends DecoyScript {
        private static final String LIFE_SOURCE = "decoy totem speed run";
        private static final int SPEED_USES = 3;
        private int phase;
        private int tick;
        private int releaseAt = -1;
        private int key;
        private int slot;
        private int sinceUse = -1;
        private int sincePlaced = -1;
        private int placedSeen;
        private boolean wasOnCooldown;
        private double turn;
        private double standX;
        private double standY;
        private double manaBefore;
        private double lifeAtUse;
        private double cursorX;
        private double cursorY;
        private Totem totem;
        private double totemLifeLast;
        private int totemShotsSeen;
        private int goneAt = -1;
        private int tauntShotAt = -1;
        private boolean tauntShot;
        private final java.util.List<Monster> drowned = new java.util.ArrayList<>();
        private Monster farDrowned;
        private SandSpitter spitter;
        private final java.util.List<Double> monsterLives = new java.util.ArrayList<>();
        private int speedUses;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "decoy_totem_use";
        }

        @Override
        protected void script() {
            then(1, () -> {
                player.setLevel(4);
                wearVigilant(player, decoy, null, null);
                placeForTheRun();
                buildMonsters();
                slot = slotOf(GemType.DECOY_TOTEM);
                key = keyOf(GemType.DECOY_TOTEM);
                aimAt(300);
                note(String.format(java.util.Locale.ROOT, "setup: Marauder level %d (life %.0f, mana %.0f), %s in a "
                                + "Plate Vest, %s in the main hand; skill bar: Heavy Strike in slot %d, Decoy Totem in slot "
                                + "%d (key %s), enabled = %b; the player at (%.0f, %.0f), facing %.0f degrees; the cursor "
                                + "300 px in front at (%.0f, %.0f); %s", player.getLevel(), player.getLife(),
                        player.getMana(), gem(decoy), player.getWeaponClass(), slotOf(GemType.HEAVY_STRIKE), slot,
                        player.getSkillBar().getKeyName(slot), player.isGemEnabled(decoy), standX, standY,
                        Math.toDegrees(turn), cursorX, cursorY, monsterPlaces()));
            });
            then(20, () -> {
                FrameCapture.request("decoy_totem_use_ready");
                note("AC10 decoy_totem_use_ready: on cooldown = " + player.getCooldowns().isOnCooldown(decoy) + ", sweep cover "
                        + player.getCooldowns().cooldownShare(decoy) + " (no sweep), totems " + player.getTotems().size());
            });
            then(1, () -> {
                note("AC5 before the totem: " + targets());
                manaBefore = player.getMana();
                lifeAtUse = player.getLife();
                phase = 1;
                press();
            });
            // The rest follows the updates (everyUpdate) and stops the game itself.
            then(100000, () -> {
            });
        }

        // A spot of open sand where the whole set-up fits (the totem, the monsters, the range limit),
        // laid out across the screen (right or left of the player) so all of it shows.
        private void placeForTheRun() {
            double[][] offsets = {{300, 0}, {420, -70}, {420, 70}, {440, 0}, {-33, 499}, {540, 0}, {520, 0}, {200, 0},
                    {100, 0}, {300, -60}, {300, 60}, {360, 0}};
            double[][] starts = {{0, 0}, {420, 120}, {380, -160}, {300, 260}, {-380, 200}, {260, 0}, {-300, -200},
                    {600, 300}, {-600, 300}, {0, 400}};
            double[] turns = {0, Math.PI, Math.PI / 18, -Math.PI / 18, Math.PI - Math.PI / 18, Math.PI + Math.PI / 18,
                    Math.PI / 9, -Math.PI / 9, Math.PI - Math.PI / 9, Math.PI + Math.PI / 9};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            search:
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                for (double candidate : turns) {
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, candidate);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        turn = candidate;
                        break search;
                    }
                }
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void buildMonsters() {
            double[][] near = {{420, -70}, {420, 70}, {440, 0}};
            for (int i = 0; i < near.length; i++) {
                double[] at = turned(near[i], turn);
                drowned.add(addWalker(new Monster(at[0], at[1], 5510 + i)));
            }
            // 500 px from the player (it notices and chases the player) and 600 px from the totem's spot.
            double[] far = turned(new double[]{-33, 499}, turn);
            farDrowned = addWalker(new Monster(far[0], far[1], 5514));
            double[] spit = turned(new double[]{540, 0}, turn);
            spitter = (SandSpitter) addWalker(new SandSpitter(spit[0], spit[1], 5515, 1));
        }

        private Monster addWalker(Monster monster) {
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - monster.getFeetX(),
                    player.getFeetY() - monster.getFeetY()));
            zone.getInstance().addMonsterNow(monster);
            return monster;
        }

        private String monsterPlaces() {
            StringBuilder text = new StringBuilder("monsters: ");
            double[] spot = turned(new double[]{300, 0}, turn);
            for (Monster monster : allMonsters()) {
                text.append(String.format(java.util.Locale.ROOT, "%s %.0f px from the player, %.0f px from the totem's "
                                + "spot; ", monster.getTypeName(), distance(monster, player.getFeetX(), player.getFeetY()),
                        distance(monster, spot[0], spot[1])));
            }
            return text.toString();
        }

        private java.util.List<Monster> allMonsters() {
            java.util.List<Monster> all = new java.util.ArrayList<>(drowned);
            if (farDrowned != null) {
                all.add(farDrowned);
            }
            if (spitter != null) {
                all.add(spitter);
            }
            return all;
        }

        private static double distance(Monster monster, double x, double y) {
            return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
        }

        private String targets() {
            StringBuilder text = new StringBuilder();
            int i = 1;
            for (Monster monster : drowned) {
                text.append("Drowned ").append(i++).append(" target = ").append(targetOf(monster)).append(", ");
            }
            if (farDrowned != null) {
                text.append(String.format(java.util.Locale.ROOT, "Drowned 4 (%.0f px from the totem's spot) target = %s, ",
                        totem == null ? distance(farDrowned, cursorX, cursorY)
                                : distance(farDrowned, totem.getFeetX(), totem.getFeetY()), targetOf(farDrowned)));
            }
            if (spitter != null) {
                text.append("Sand Spitter target = ").append(targetOf(spitter));
            }
            return text.toString();
        }

        // The cursor this far in front of the player (along the run's turn).
        private void aimAt(double distance) {
            double[] at = turned(new double[]{distance, 0}, turn);
            cursorX = at[0];
            cursorY = at[1];
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(cursorX), zone.getCamera().toScreenY(cursorY)));
        }

        private void press() {
            pressKey(game, key, true);
            releaseAt = tick + 1;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (releaseAt >= 0 && tick >= releaseAt) {
                pressKey(game, key, false);
                releaseAt = -1;
            }
            boolean onCooldown = player.getCooldowns().isOnCooldown(decoy);
            boolean used = onCooldown && !wasOnCooldown;
            wasOnCooldown = onCooldown;
            if (used) {
                sinceUse = 0;
            } else if (sinceUse >= 0) {
                sinceUse++;
            }
            boolean placed = zone.getCombat().getLog().getTotemsPlaced() > placedSeen;
            placedSeen = zone.getCombat().getLog().getTotemsPlaced();
            if (placed) {
                totem = zone.getCombat().getLog().getLastTotem();
                totemLifeLast = totem.getLife();
                sincePlaced = 0;
                goneAt = -1;
            } else if (sincePlaced >= 0) {
                sincePlaced++;
            }
            switch (phase) {
                case 1 -> mainRun(used, placed);
                case 2 -> farUse(used, placed);
                case 3 -> rockUse();
                case 4 -> standingRun(used, placed);
                case 5 -> speedRun(used, placed);
                default -> {
                }
            }
        }

        // AC3, AC5, AC6 (1), AC10: the first use among the four Drowned and the Sand Spitter.
        private void mainRun(boolean used, boolean placed) {
            if (used) {
                double regen = player.getMaximumMana() * player.getStats().get(Stat.MANA_REGENERATION_PERCENT) / 100 / 60;
                note(String.format(java.util.Locale.ROOT, "AC3 use through key %s with the cursor %.0f px away on open "
                                + "ground: used = true, mana %.2f -> %.2f (spent %.2f with this update's regeneration "
                                + "%.3f added back), cooldown %d updates, casting (attack state) = %b, totems now %d",
                        player.getSkillBar().getKeyName(slot), Math.hypot(cursorX - standX, cursorY - standY), manaBefore,
                        player.getMana(), manaBefore - player.getMana() + regen, regen,
                        player.getCooldowns().getCooldown(decoy).remaining(), player.getState() == Creature.State.ATTACK,
                        player.getTotems().size()));
            }
            if (sinceUse == 30) {
                FrameCapture.request("decoy_totem_use_cast");
                note(String.format(java.util.Locale.ROOT, "AC10 decoy_totem_use_cast, 30 updates after the use: player "
                                + "state %s, cast %.2f done, totems %d, player at (%.1f, %.1f) (moved %.1f px)",
                        player.getState(), player.getStateProgress(), player.getTotems().size(), player.getFeetX(),
                        player.getFeetY(), Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY)));
            }
            if (placed) {
                note(String.format(java.util.Locale.ROOT, "AC3 the totem appeared %d updates after the use (the cast: "
                                + "60 +-6 = %b, %.2f s); the player moved %.1f px during it (standing still = %b); totem %s, "
                                + "%.1f px from the cursor point (+-2 = %b), %.1f px from the player; totem time left "
                                + "%.2f s counted from the end of the cast (8.0 +-0.1 = %b); totems alive %d",
                        sinceUse, Math.abs(sinceUse - 60) <= 6, sinceUse / 60.0,
                        Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY),
                        Math.hypot(player.getFeetX() - standX, player.getFeetY() - standY) < 0.5, totemState(totem),
                        Math.hypot(totem.getFeetX() - cursorX, totem.getFeetY() - cursorY),
                        Math.hypot(totem.getFeetX() - cursorX, totem.getFeetY() - cursorY) <= 2,
                        Math.hypot(totem.getFeetX() - standX, totem.getFeetY() - standY), totem.getSecondsLeft(),
                        Math.abs(totem.getSecondsLeft() - 8.0) <= 0.1, player.getTotems().size()));
            }
            if (sincePlaced == 3) {
                note("AC5 3 updates after the totem: " + targets() + "; taunted (Monster.getTaunter) Drowned 1-3: "
                        + (drowned.get(0).getTaunter() != null) + ", " + (drowned.get(1).getTaunter() != null) + ", "
                        + (drowned.get(2).getTaunter() != null) + "; taunt radius " + Math.round(Totem.TAUNT_RADIUS) + " px");
            }
            if (sinceUse == 120) {
                FrameCapture.request("decoy_totem_use_cooldown");
                double share = player.getCooldowns().cooldownShare(decoy);
                note(String.format(java.util.Locale.ROOT, "AC10 decoy_totem_use_cooldown (120 updates after the use): "
                                + "cooldown left %d of 240 updates, sweep fraction %.3f (0.50 +-0.04 = %b), seconds shown "
                                + "%s; totem %s", player.getCooldowns().getCooldown(decoy).remaining(), share, Math.abs(share - 0.5) <= 0.04,
                        f1(player.getCooldowns().cooldownSecondsLeft(decoy)), totemState(totem)));
            } else if (sinceUse == 122) {
                note(String.format(java.util.Locale.ROOT, "AC10 sweep fraction drawn on slot %d in the shot's frame: %.3f",
                        slot, zone.getHud().sweepDrawnOn(slot)));
            }
            if (totem != null && goneAt < 0) {
                watchTotem();
            }
        }

        // While the first totem stands: the Drowned reaching it (the taunt shot), the spit on it,
        // then its end and the Drowned going back to the player.
        private void watchTotem() {
            if (!totem.isDead()) {
                if (!tauntShot && tauntShotAt < 0 && allAtTotem() && totem.getLife() < totem.getMaximumLife()) {
                    // The mouse on a point of the totem no Drowned covers, for its name plate.
                    placeMouse(totemOnlyPoint());
                    tauntShotAt = tick + 3;
                    if (Math.abs(sinceUse + 3 - 120) <= 2) {
                        tauntShotAt = tick + 6;
                    }
                }
                if (tick == tauntShotAt) {
                    tauntShot = true;
                    FrameCapture.request("decoy_totem_use_taunt");
                    note(String.format(java.util.Locale.ROOT, "AC10 decoy_totem_use_taunt, %d updates after the totem: "
                                    + "%s; Drowned 1-3 at %.0f, %.0f, %.0f px from it (states %s, %s, %s); the player's life "
                                    + "%.1f (at the use %.1f: not attacked = %b); totem under the mouse = %b, monster under the "
                                    + "mouse = %s; totem %s", sincePlaced, targets(),
                            distance(drowned.get(0), totem.getFeetX(), totem.getFeetY()),
                            distance(drowned.get(1), totem.getFeetX(), totem.getFeetY()),
                            distance(drowned.get(2), totem.getFeetX(), totem.getFeetY()), drowned.get(0).getState(),
                            drowned.get(1).getState(), drowned.get(2).getState(), player.getLife(), lifeAtUse,
                            player.getLife() >= lifeAtUse - 1e-9,
                            zone.totemAt(game.getMouse().getX(), game.getMouse().getY()) == totem,
                            zone.monsterAt(game.getMouse().getX(), game.getMouse().getY()) == null ? "none" : "a monster",
                            totemState(totem)));
                }
                if (zone.getEffects().getTotemShots() > totemShotsSeen) {
                    totemShotsSeen = zone.getEffects().getTotemShots();
                    SkillEffects.MonsterShot shot = zone.getEffects().getLastTotemShot();
                    if (totemShotsSeen == 1) {
                        note(String.format(java.util.Locale.ROOT, "AC5 the Sand Spitter's spit: hit totem (shooter %s, "
                                        + "%.0f px from the totem), damage %.2f; the totem's life %.2f -> %.2f (lost %.2f: "
                                        + "the spit's damage = %b); the projectile was used up there (the player's life %.1f, "
                                        + "unchanged = %b)", shot.shooter().getTypeName(),
                                distance(spitter, totem.getFeetX(), totem.getFeetY()), shot.damage().total(), totemLifeLast,
                                totem.getLife(), totemLifeLast - totem.getLife(),
                                Math.abs(shot.lifeLost() - shot.damage().total()) < 1e-9, player.getLife(),
                                player.getLife() >= lifeAtUse - 1e-9));
                    }
                }
                totemLifeLast = totem.getLife();
                return;
            }
            goneAt = sincePlaced;
            note(String.format(java.util.Locale.ROOT, "AC6 the totem is gone %d updates after it appeared: %s (\"totem "
                            + "died\" = %b); its life %.0f at the start; blows aimed at it %d, landed %d (misses = %d), "
                            + "spits on it %d; the player's life %.1f while it stood (at the use %.1f: unchanged = %b)",
                    sincePlaced, totemState(totem), totem.hasDied(), totem.getMaximumLife(), totem.getBlowsAimed(),
                    totem.getBlowsLanded(), totem.getBlowsAimed() - totem.getBlowsLanded(), totemShotsSeen,
                    player.getLife(), lifeAtUse, player.getLife() >= lifeAtUse - 1e-9));
        }

        // A screen point over the totem and over no monster (its pole first, then around it).
        private java.awt.Point totemOnlyPoint() {
            int feetX = zone.getCamera().toScreenX(totem.getFeetX());
            int feetY = zone.getCamera().toScreenY(totem.getFeetY());
            for (int up = 120; up >= 0; up -= 10) {
                for (int side : new int[]{0, -12, 12, -24, 24}) {
                    java.awt.Point point = new java.awt.Point(feetX + side, feetY - up);
                    if (zone.totemAt(point.x, point.y) == totem && zone.monsterAt(point.x, point.y) == null) {
                        return point;
                    }
                }
            }
            return new java.awt.Point(feetX, feetY - 100);
        }

        private boolean allAtTotem() {
            for (Monster monster : drowned) {
                if (distance(monster, totem.getFeetX(), totem.getFeetY()) > 95) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (phase == 1 && goneAt >= 0) {
                int after = sincePlaced - goneAt;
                boolean allBack = true;
                for (Monster monster : drowned) {
                    allBack &= "player".equals(targetOf(monster));
                }
                if (allBack || after >= 30) {
                    note("AC6 " + after + " updates after the totem was gone: " + targets() + "; all three Drowned back on "
                            + "the player within 30 updates = " + (allBack && after <= 30));
                    endMainRun();
                }
            }
        }

        private void endMainRun() {
            for (Monster monster : allMonsters()) {
                zone.getInstance().removeMonsterNow(monster);
            }
            drowned.clear();
            farDrowned = null;
            spitter = null;
            player.respawn(standX, standY);
            phase = 2;
            sinceUse = -1;
            totem = null;
        }

        // AC3: a use with the cursor 900 px away puts the totem at the range limit; AC6 (2): that
        // totem, left alone, expires.
        private void farUse(boolean used, boolean placed) {
            if (sinceUse < 0 && totem == null && releaseAt < 0 && !player.getCooldowns().isOnCooldown(decoy) && player.canAct()) {
                // Sideways on the screen, where the 520 px point is open.
                int side = zone.isOpenGround(standX + Totem.PLACEMENT_RANGE, standY) ? 1 : -1;
                cursorX = standX + side * 900;
                cursorY = standY;
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(cursorX), zone.getCamera().toScreenY(cursorY)));
                manaBefore = player.getMana();
                press();
                return;
            }
            if (placed) {
                double away = Math.hypot(totem.getFeetX() - player.getFeetX(), totem.getFeetY() - player.getFeetY());
                note(String.format(java.util.Locale.ROOT, "AC3 a use with the cursor %.0f px away: the totem at %.1f px from "
                                + "the player (the range limit %.0f px +-10 = %b), on the line to the cursor (%.1f px off it); "
                                + "%s", Math.hypot(cursorX - player.getFeetX(), cursorY - player.getFeetY()), away,
                        Totem.PLACEMENT_RANGE, Math.abs(away - 520) <= 10, Math.abs(totem.getFeetY() - cursorY),
                        totemState(totem)));
            }
            if (totem != null && totem.isDead()) {
                note(String.format(java.util.Locale.ROOT, "AC6 the totem left alone: \"totem expired\" = %b after %d "
                                + "updates (480 +-3 = %b), its life %.0f of %.0f (untouched = %b)", totem.hasExpired(),
                        sincePlaced, Math.abs(sincePlaced - 480) <= 3, totem.getLife(), totem.getMaximumLife(),
                        totem.getLife() == totem.getMaximumLife()));
                totem = null;
                sinceUse = -1;
                phase = 3;
            }
        }

        // AC3: a use on rock is refused with a line, nothing spent.
        private int rockAt = -1;

        private void rockUse() {
            if (rockAt < 0) {
                if (player.getCooldowns().isOnCooldown(decoy) || !player.canAct()) {
                    return;
                }
                double[] rock = rockSpot();
                if (rock == null) {
                    note("AC3 no rock or water within the placement range of the player: the rock use was not tried");
                    phase = 4;
                    return;
                }
                cursorX = rock[0];
                cursorY = rock[1];
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(cursorX), zone.getCamera().toScreenY(cursorY)));
                manaBefore = player.getMana();
                placedSeen = zone.getCombat().getLog().getTotemsPlaced();
                rockAt = tick;
                press();
                return;
            }
            if (tick == rockAt + 2) {
                note(String.format(java.util.Locale.ROOT, "AC3 a use with the cursor on rock / not walkable ground %.0f px "
                                + "away (open ground there = %b): refused = %b, line \"%s\", mana %.2f -> %.2f (no mana spent "
                                + "= %b), on cooldown %b, playing a cast %b, totems placed in all %d, standing %d: the game "
                                + "here refuses (it does not move the totem to the nearest floor)",
                        Math.hypot(cursorX - player.getFeetX(), cursorY - player.getFeetY()), zone.isOpenGround(cursorX, cursorY),
                        zone.getCombat().getLog().wasLastTotemRefused(), zone.getClosedLine(), manaBefore, player.getMana(),
                        player.getMana() >= manaBefore - 1e-9, player.getCooldowns().isOnCooldown(decoy),
                        player.getState() == Creature.State.ATTACK, zone.getCombat().getLog().getTotemsPlaced(), player.getTotems().size()));
                sinceUse = -1;
                phase = 4;
            }
        }

        // The nearest point within the placement range (and on the screen) that is not open ground.
        private double[] rockSpot() {
            for (double radius = 120; radius <= 500; radius += 20) {
                for (int step = 0; step < 36; step++) {
                    double angle = step * Math.PI / 18;
                    double x = player.getFeetX() + radius * Math.cos(angle);
                    double y = player.getFeetY() + radius * 0.8 * Math.sin(angle);
                    if (!zone.isOpenGround(x, y)) {
                        return new double[]{x, y};
                    }
                }
            }
            return null;
        }

        // AC7: a totem beside three standing Drowned for its whole time: nobody loses life.
        private void standingRun(boolean used, boolean placed) {
            if (sinceUse < 0 && totem == null && releaseAt < 0 && !player.getCooldowns().isOnCooldown(decoy) && player.canAct()) {
                aimAt(300);
                double[][] beside = {{300, -60}, {300, 60}, {360, 0}};
                for (int i = 0; i < beside.length; i++) {
                    double[] at = turned(beside[i], turn);
                    drowned.add(addDrowned(at[0], at[1], 5520 + i, 60));
                }
                lifeAtUse = player.getLife();
                press();
                return;
            }
            if (placed) {
                monsterLives.clear();
                for (Monster monster : drowned) {
                    monsterLives.add(monster.getLife());
                }
                lifeAtUse = player.getLife();
            }
            if (totem != null && sincePlaced == 480) {
                StringBuilder lives = new StringBuilder();
                boolean same = true;
                for (int i = 0; i < drowned.size(); i++) {
                    lives.append(String.format(java.util.Locale.ROOT, "%.1f -> %.1f; ", monsterLives.get(i),
                            drowned.get(i).getLife()));
                    same &= drowned.get(i).getLife() == monsterLives.get(i);
                }
                note(String.format(java.util.Locale.ROOT, "AC7 a totem beside three standing Drowned (%.0f, %.0f, %.0f px "
                                + "from it) for 480 updates: their life %sunchanged = %b; the player's life %.1f -> %.1f "
                                + "(unchanged = %b); damage dealt by totem = 0 (it has no attack: base_deal_no_damage); totem %s",
                        distance(drowned.get(0), totem.getFeetX(), totem.getFeetY()),
                        distance(drowned.get(1), totem.getFeetX(), totem.getFeetY()),
                        distance(drowned.get(2), totem.getFeetX(), totem.getFeetY()), lives, same, lifeAtUse,
                        player.getLife(), player.getLife() >= lifeAtUse - 1e-9, totemState(totem)));
                for (Monster monster : drowned) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                drowned.clear();
                totem = null;
                sinceUse = -1;
                phase = 5;
            }
        }

        // AC11: eight Drowned around the totem's spot; three totems, each once the cooldown is over.
        private void speedRun(boolean used, boolean placed) {
            if (frames.isEmpty() && speedUses == 0 && drowned.isEmpty()) {
                player.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 2000, LIFE_SOURCE));
                player.respawn(standX, standY);
                aimAt(300);
                double[] spot = turned(new double[]{300, 0}, turn);
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    double x = spot[0] + 200 * Math.cos(angle);
                    double y = spot[1] + 150 * Math.sin(angle);
                    if (zone.isOpenGround(x, y)) {
                        drowned.add(addWalker(new Monster(x, y, 5530 + i)));
                    }
                }
                note("AC11 speed run: " + drowned.size() + " Drowned around the totem's spot (they walk and attack), "
                        + "Decoy Totem used " + SPEED_USES + " times, each once the last cooldown is over");
            }
            frames.add(game.getLastFrameMillis());
            if (placed) {
                speedUses++;
            }
            if (speedUses < SPEED_USES && releaseAt < 0 && !player.getCooldowns().isOnCooldown(decoy) && player.canAct()) {
                press();
            }
            if (speedUses >= SPEED_USES && frames.size() >= SAMPLE) {
                note(frameTimeSummary("AC11 all " + frames.size() + " updates, " + speedUses + " totems", frames));
                note(frameLimits("AC11 all " + frames.size() + " updates", frames));
                java.util.List<Double> first = frames.subList(0, SAMPLE);
                note(frameTimeSummary("AC11 first " + first.size() + " updates", first));
                note(frameLimits("AC11 first " + first.size() + " updates", first));
                player.getStats().removeSource(LIFE_SOURCE);
                phase = 6;
                game.stop();
            }
        }
    }
}
