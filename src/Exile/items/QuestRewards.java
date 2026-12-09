package Exile.items;

import Exile.actors.CharacterClass;
import Exile.GameFiles;
import Exile.combat.GemType;
import Exile.world.QuestFlags;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The quest reward offers of Act 1, read once from resources/quest_rewards.txt (copied from
// the game's tables questrewardoffers, questrewards and baseitemtypes): each offer's items per
// class, and the flag set when the player takes one. An offered item the game has (a skill or
// support gem already built, an Act 1 Book of Skill or of Regrets) can be taken; any other (a
// flask base, a gem not built yet) is listed by its table name and marked not built.
public final class QuestRewards {
    private static final String FILE = "quest_rewards.txt";
    // The file writes classes and base items without these prefixes.
    private static final String CHARACTERS = "Metadata/Characters/";
    private static final String ITEMS = "Metadata/Items/";
    // The game's base item ids of the gems built so far (T:baseitemtypes, see the name lines of
    // the file), so an offered row finds its gem.
    private static final Map<String, GemType> GEMS = Map.ofEntries(
            Map.entry("Metadata/Items/Gems/SkillGemHeavyStrike", GemType.HEAVY_STRIKE),
            Map.entry("Metadata/Items/Gems/SkillGemGroundSlam", GemType.GROUND_SLAM),
            Map.entry("Metadata/Items/Gems/SkillGemFireball", GemType.FIREBALL),
            Map.entry("Metadata/Items/Gems/SkillGemMoltenStrike", GemType.MOLTEN_STRIKE),
            Map.entry("Metadata/Items/Gems/SkillGemShieldCrush", GemType.SHIELD_CRUSH),
            Map.entry("Metadata/Items/Gems/SkillGemSteelskin", GemType.STEELSKIN),
            Map.entry("Metadata/Items/Gems/SkillGemVigilantStrike", GemType.VIGILANT_STRIKE),
            Map.entry("Metadata/Items/Gems/SkillGemDecoyTotem", GemType.DECOY_TOTEM),
            Map.entry("Metadata/Items/Gems/SkillGemShieldCharge", GemType.SHIELD_CHARGE),
            Map.entry("Metadata/Items/Gems/SkillGemLeapSlam", GemType.LEAP_SLAM),
            Map.entry("Metadata/Items/Gems/SkillGemVitality", GemType.VITALITY),
            Map.entry("Metadata/Items/Gems/SkillGemEnduringCry", GemType.ENDURING_CRY),
            Map.entry("Metadata/Items/Gems/SkillGemIntimidatingCry", GemType.INTIMIDATING_CRY),
            Map.entry("Metadata/Items/Gems/SkillGemBurningArrow", GemType.BURNING_ARROW),
            Map.entry("Metadata/Items/Gems/SkillGemDoubleStrike", GemType.DOUBLE_STRIKE),
            Map.entry("Metadata/Items/Gems/SkillGemViperStrike", GemType.VIPER_STRIKE),
            Map.entry("Metadata/Items/Gems/SupportGemLesserPoison", GemType.CHANCE_TO_POISON),
            Map.entry("Metadata/Items/Gems/SkillGemHolyStrike", GemType.HOLY_STRIKE),
            Map.entry("Metadata/Items/Gems/SupportGemHallow", GemType.HALLOW),
            Map.entry("Metadata/Items/Gems/SkillGemThrownWeapon", GemType.SPECTRAL_THROW),
            Map.entry("Metadata/Items/Gems/SupportGemPrismaticBurst", GemType.PRISMATIC_BURST),
            Map.entry("Metadata/Items/Gems/SupportGemAddedFireDamage", GemType.ADDED_FIRE_DAMAGE),
            Map.entry("Metadata/Items/Gems/SupportGemFasterAttack", GemType.FASTER_ATTACKS),
            Map.entry("Metadata/Items/Gems/SupportGemLesserMultipleProjectiles", GemType.MULTIPLE_PROJECTILES),
            Map.entry("Metadata/Items/Gems/SupportGemIncreasedAreaOfEffect", GemType.INCREASED_AREA_OF_EFFECT),
            Map.entry("Metadata/Items/Gems/SupportGemRuthless", GemType.RUTHLESS),
            Map.entry("Metadata/Items/Gems/SupportGemChanceToBleed", GemType.CHANCE_TO_BLEED),
            Map.entry("Metadata/Items/Gems/SupportGemOnslaught", GemType.MOMENTUM),
            Map.entry("Metadata/Items/Gems/SupportGemSpiritStrike", GemType.ANCESTRAL_CALL),
            Map.entry("Metadata/Items/Gems/SupportGemMeleeSplash", GemType.MELEE_SPLASH),
            Map.entry("Metadata/Items/Gems/SupportGemLifetap", GemType.LIFETAP),
            Map.entry("Metadata/Items/Gems/SupportGemFlamewood", GemType.FLAMEWOOD),
            Map.entry("Metadata/Items/Gems/SupportGemArcaneSurge", GemType.ARCANE_SURGE));
    public static final String NOT_BUILT = "Not built yet in this game";

    // One T:questrewards row. characters: the T:characters Id it is for, or null for every
    // class; level and stack: RewardLevel and RewardStack.
    public record Reward(int row, String offerId, String characters, String baseId, int level, int stack) {
        // True if the row is for that class (or for every class).
        public boolean isFor(CharacterClass characterClass) {
            return characters == null || characters.equals(characterClass.getCharactersId());
        }
    }

    // One offered item as the window shows it: its name, the gem it is, or the quest book it is
    // (both null: not built).
    public record Offered(Reward reward, String name, GemType gem, ItemBase book) {
        public boolean isBuilt() {
            return gem != null || book != null;
        }

        // The item the player gets (a gem at the row's level, or the book), or null when not built.
        public Item makeItem() {
            if (book != null) {
                return new Item(book);
            }
            if (gem == null) {
                return null;
            }
            Item item = new Item(gemBase(gem));
            item.setGemLevelAndExperience(reward.level(), 0);
            return item;
        }

        // Why it can't be taken, or null.
        public String reason() {
            if (isBuilt()) {
                return null;
            }
            String kind = reward.baseId().contains("/Flasks/") ? "flask" : reward.baseId().contains("/SkillBooks/")
                    ? "Book of Skill" : "gem";
            return NOT_BUILT + " (this " + kind + " is only listed)";
        }
    }

    // One T:questrewardoffers row and its rows of T:questrewards in table order.
    public static final class Offer {
        private final String id;
        private final String takenFlag;
        private final String questId;
        private final int row;
        private final List<Reward> rewards = new ArrayList<>();

        private Offer(String id, String takenFlag, String questId, int row) {
            this.id = id;
            this.takenFlag = takenFlag;
            this.questId = questId;
            this.row = row;
        }

        public String getId() {
            return id;
        }

        // QuestFlag: the flag set for good when the reward is taken (null: none in the table).
        public String takenFlag() {
            return takenFlag;
        }

        public String getQuestId() {
            return questId;
        }

        // The offer's row in T:questrewardoffers.
        public int getRow() {
            return row;
        }

        public List<Reward> getRewards() {
            return List.copyOf(rewards);
        }

        // True once the reward was taken (the flag is set).
        public boolean isTaken(QuestFlags flags) {
            return takenFlag != null && flags.has(takenFlag);
        }

        // The items offered to the class, in table order.
        public List<Offered> itemsFor(CharacterClass characterClass) {
            List<Offered> items = new ArrayList<>();
            for (Reward reward : rewards) {
                if (reward.isFor(characterClass)) {
                    items.add(new Offered(reward, get().nameOf(reward.baseId()), GEMS.get(reward.baseId()),
                            ItemBase.ofQuestId(reward.baseId())));
                }
            }
            return items;
        }
    }

    private static QuestRewards loaded;

    private final Map<String, Offer> offers = new LinkedHashMap<>();
    private final Map<String, String> names = new HashMap<>();

    public static synchronized QuestRewards get() {
        if (loaded == null) {
            loaded = new QuestRewards(GameFiles.readLines(FILE));
        }
        return loaded;
    }

    private QuestRewards(List<String> lines) {
        for (String line : lines) {
            int comment = line.indexOf(" # ");
            String content = (comment >= 0 ? line.substring(0, comment) : line).trim();
            if (content.isEmpty() || content.startsWith("#")) {
                continue;
            }
            String[] fields = content.split(" \\| ");
            switch (fields[0]) {
                case "offer" -> offers.put(fields[1], new Offer(fields[1], fields[2].equals("-") ? null : fields[2],
                        fields[3], offers.size()));
                case "reward" -> {
                    Offer offer = offers.get(fields[2]);
                    if (offer == null) {
                        throw new RuntimeException(FILE + ": reward of an unknown offer: " + line);
                    }
                    offer.rewards.add(new Reward(Integer.parseInt(fields[1]), fields[2],
                            fields[3].equals("-") ? null : CHARACTERS + fields[3], ITEMS + fields[4],
                            Integer.parseInt(fields[5]), Integer.parseInt(fields[6])));
                }
                case "name" -> names.put(ITEMS + fields[1], fields[2]);
                default -> throw new RuntimeException(FILE + ": unknown line: " + line);
            }
        }
    }

    // The offer with that id (T:questrewardoffers Id), or null.
    public Offer offer(String id) {
        return offers.get(id);
    }

    // Every offer in table order.
    public List<Offer> getOffers() {
        return List.copyOf(offers.values());
    }

    // True if the item's name was copied from T:baseitemtypes (else it is made from the id).
    public boolean hasTableName(String baseId) {
        return names.containsKey(baseId);
    }

    // The item's T:baseitemtypes Name, or for an item whose name wasn't copied, its id's last
    // part in words ("SkillGemFrostBolt" -> "Frost Bolt").
    public String nameOf(String baseId) {
        String name = names.get(baseId);
        if (name != null) {
            return name;
        }
        String last = baseId.substring(baseId.lastIndexOf('/') + 1).replaceFirst("^(SkillGem|SupportGem)", "");
        String words = last.replaceAll("([a-z])([A-Z])", "$1 $2");
        return baseId.contains("/SupportGem") ? words + " Support" : words;
    }

    // The gem item base of a gem.
    static ItemBase gemBase(GemType gem) {
        for (ItemBase base : ItemBase.values()) {
            if (base.getGem() == gem) {
                return base;
            }
        }
        throw new IllegalStateException("No item base for the gem " + gem);
    }
}
