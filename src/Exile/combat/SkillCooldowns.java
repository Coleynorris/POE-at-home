package Exile.combat;

import Engine.Cooldown;
import Exile.actors.Player;
import Exile.items.Item;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// The cooldowns of the player's skills, owned by Player: one timer per skill (its active gem),
// the buffs that hold a timer while they run (Steelskin), the "ready" flashes, and what the skill
// bar shows of the wait. It only reads the player's buff list, never changes it.
public final class SkillCooldowns {
    // Skills with a cooldown: one timer per skill (its active gem), made at its first use. A
    // skill whose cooldown does not recover during its buff (Steelskin) holds its timer while
    // that buff runs. A skill that just became ready flashes on the skill bar for a few updates.
    public static final String ON_COOLDOWN = "Skill is on cooldown";
    public static final int READY_FLASH_UPDATES = 6;
    private final Map<Item, Cooldown> cooldowns = new IdentityHashMap<>();
    private final Map<Item, Buff> cooldownHeldBy = new IdentityHashMap<>();
    private final Map<Item, Integer> readyFlashes = new IdentityHashMap<>();
    // The player's timed effects running (Player's own list): read to know if a holder still runs.
    private final List<Buff> buffs;

    public SkillCooldowns(List<Buff> buffs) {
        this.buffs = buffs;
    }

    // A use of this gem's skill starts its cooldown, when its level has one (Vitality's switch,
    // Steelskin, Vigilant Strike...); a flash still showing from the last ready ends.
    public void start(Item gem) {
        GemType type = gem.getBase().getGem();
        int level = gem.getGemLevel();
        int cooldown = Cooldown.seconds(type.getCooldownMillis(level) / 1000.0);
        if (cooldown > 0) {
            GemLevels.CooldownRow row = GemLevels.cooldown(type, level);
            cooldowns.computeIfAbsent(gem, g -> new Cooldown(row.storedUses())).tryUse(cooldown);
            readyFlashes.remove(gem);
        }
    }

    // This gem's cooldown does not recover while the buff runs (Steelskin's guard).
    public void hold(Item gem, Buff buff) {
        cooldownHeldBy.put(gem, buff);
    }

    // One update: the flashes count down, then each cooldown runs, except one held by its skill's
    // buff still running. One that finishes starts its skill's ready flash.
    public void update() {
        readyFlashes.replaceAll((gem, left) -> left - 1);
        readyFlashes.values().removeIf(left -> left <= 0);
        for (Map.Entry<Item, Cooldown> entry : cooldowns.entrySet()) {
            Item gem = entry.getKey();
            Cooldown cooldown = entry.getValue();
            if (isCooldownHeld(gem) || cooldown.isReady()) {
                continue;
            }
            cooldown.tick();
            if (cooldown.isReady()) {
                readyFlashes.put(gem, READY_FLASH_UPDATES);
            }
        }
    }

    private boolean isCooldownHeld(Item gem) {
        Buff holder = cooldownHeldBy.get(gem);
        if (holder != null && !buffs.contains(holder)) {
            cooldownHeldBy.remove(gem);
            return false;
        }
        return holder != null;
    }

    // True while the skill of this gem can't be used again: its cooldown runs or is held by its buff.
    public boolean isOnCooldown(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        return cooldown != null && cooldown.uses() == 0;
    }

    // The cooldown's timer of this gem's skill, or null before its first use (or without one).
    public Cooldown getCooldown(Item gem) {
        return cooldowns.get(gem);
    }

    // What the skill bar shows of a skill's wait: the share of the icon the dark sweep covers
    // (1 just after the use, 0 when ready) and the seconds left. While the buff holds the
    // cooldown, the wait is the buff's time left plus the whole cooldown, over the buff's
    // length plus the cooldown; once the cooldown runs, its own share (remaining / cooldown).
    public double cooldownShare(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        if (cooldown == null || !isOnCooldown(gem)) {
            return 0;
        }
        Buff holder = cooldownHeldBy.get(gem);
        if (holder != null && buffs.contains(holder)) {
            int whole = GemType.STEELSKIN_DURATION_MILLIS * Player.getUpdatesPerSecond() / 1000 + cooldown.remaining();
            return Math.min(1, (double) (holder.getUpdatesLeft() + cooldown.remaining()) / whole);
        }
        return cooldown.fraction();
    }

    public double cooldownSecondsLeft(Item gem) {
        Cooldown cooldown = cooldowns.get(gem);
        if (cooldown == null || !isOnCooldown(gem)) {
            return 0;
        }
        Buff holder = cooldownHeldBy.get(gem);
        int held = holder != null && buffs.contains(holder) ? holder.getUpdatesLeft() : 0;
        return (double) (held + cooldown.remaining()) / Player.getUpdatesPerSecond();
    }

    // Updates left of the flash of a skill that just became ready (0: none).
    public int readyFlashLeft(Item gem) {
        return readyFlashes.getOrDefault(gem, 0);
    }
}
