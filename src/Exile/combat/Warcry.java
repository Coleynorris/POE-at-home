package Exile.combat;

import Exile.actors.Monster;
import Exile.actors.Player;
import java.util.List;

// What every warcry does (Enduring Cry, Intimidating Cry): an 800 ms cast at the end of which every
// living monster within the radius around the player is taunted (it attacks the player for a few
// seconds, even if a Decoy Totem holds it), and the player gets the gem's buff, worth more the more
// monster power was in the radius (Player.applyWarcry). A new warcry only needs a gem type with the
// Warcry tag, its warcry lines in gem_levels.txt and its buff in Player.applyWarcry.
public final class Warcry {
    // The cast time of both gems (T:grantedeffects r268 EnduringCry and r9692 IntimidatingCry, CastTime 800),
    // shortened by the level's warcry_speed_+% (GemType.getWarcryCastMillis).
    public static final int CAST_MILLIS = 800;
    // The radius around the player: about 40 units (W:Warcry; unverified: not in the rows read), at the
    // project's 8.7 px per unit (TODO rule R1) = 348 px.
    public static final int RADIUS_UNITS = 40;
    public static final double RADIUS = RADIUS_UNITS * Player.PIXELS_PER_UNIT;
    // How long a warcry's taunt holds a monster (W:Warcry; unverified: the base of taunt_duration_+% is
    // not in the rows read).
    public static final int TAUNT_MILLIS = 3000;
    // The monster power of each kind of monster (W:Warcry; unverified: the power table is not in the
    // dumped data). Changed here only.
    public static final int POWER_NORMAL = 1;
    public static final int POWER_MAGIC = 2;
    public static final int POWER_RARE = 10;
    public static final int POWER_UNIQUE = 20;

    // Enduring Cry's constant stats (T:grantedeffectstatsets r268 ConstantStatsValues [5, 120]): one
    // endurance charge per this much power (endurance_charge_granted_per_X_monster_power_during_endurance_warcry)
    // and this much life regenerated per minute, in % of maximum life, per 5 power
    // (enduring_cry_life_regeneration_rate_per_minute_%_per_5_power_up_to_cap: 120 / 60 = 2 % a second). The
    // power counted for the regeneration stops at ENDURING_POWER_CAP (W:Enduring_Cry; unverified).
    public static final int POWER_PER_ENDURANCE_CHARGE = 5;
    public static final int ENDURING_REGENERATION_PER_MINUTE = 120;
    public static final int ENDURING_POWER_CAP = 20;
    // Intimidating Cry's constant stats (T:grantedeffectstatsets r9676 ConstantStatsValues [3, 2]): increased
    // movement speed per 5 power (intimidating_cry_movement_speed_+%_per_5_power_up_to_cap), the power counted
    // up to INTIMIDATING_POWER_CAP (W:Intimidating_Cry; unverified), and the melee attacks it empowers
    // (skill_empowers_next_x_melee_attacks), each dealing double damage
    // (intimidating_cry_empowerd_attacks_deal_double_damage_display). Unused empowered attacks are lost
    // EMPOWER_MILLIS after the cast (unverified).
    public static final int INTIMIDATING_SPEED_PER_5_POWER = 3;
    public static final int INTIMIDATING_POWER_CAP = 25;
    public static final int EMPOWERED_ATTACKS = 2;
    public static final double EMPOWERED_DAMAGE = 2;
    public static final int EMPOWER_MILLIS = 10000;
    // The monsters Intimidating Cry taunts are intimidated (enemies_taunted_by_your_warcies_are_intimidated):
    // they take this much more physical damage while the taunt lasts (W:Intimidate's 10 %; unverified).
    public static final int INTIMIDATED_DAMAGE_TAKEN = 10;
    // The buffs' names and descriptions (T:buffdefinitions enduring_cry r1543 and intimidating_cry).
    public static final String ENDURING_DESCRIPTION = "You are regenerating life.";
    public static final String INTIMIDATING_DESCRIPTION = "You have increased movement speed.";

    private Warcry() {
    }

    // A monster's power for a warcry: by its rarity, a unique monster (a boss) counts as unique.
    public static int powerOf(Monster monster) {
        if (monster.isUnique()) {
            return POWER_UNIQUE;
        }
        return switch (monster.getRarity()) {
            case MAGIC -> POWER_MAGIC;
            case RARE -> POWER_RARE;
            default -> POWER_NORMAL;
        };
    }

    // True for a living monster whose feet are within the radius of the player's feet.
    public static boolean reaches(Player player, Monster monster) {
        return !monster.isDead() && Math.hypot(monster.getFeetX() - player.getFeetX(),
                monster.getFeetY() - player.getFeetY()) <= RADIUS;
    }

    // The power a warcry used now would count: the sum over the living monsters in its radius (corpses
    // count for nothing: warcry_gain_mp_from_corpses is not used).
    public static int power(Player player, List<Monster> monsters) {
        int power = 0;
        for (Monster monster : monsters) {
            if (reaches(player, monster)) {
                power += powerOf(monster);
            }
        }
        return power;
    }

    // Enduring Cry: the endurance charges gained, one per 5 power (floor).
    public static int enduranceChargesFor(int power) {
        return power / POWER_PER_ENDURANCE_CHARGE;
    }

    // Enduring Cry: the life regenerated per second, % of maximum life: 2 % per full 5 power, the power
    // counted up to 20 (8 % at most).
    public static double enduringRegenerationPercent(int power) {
        return Math.min(power, ENDURING_POWER_CAP) / 5 * ENDURING_REGENERATION_PER_MINUTE / 60.0;
    }

    // Intimidating Cry: the increased movement speed, %: 3 % per full 5 power, the power counted up to 25
    // (15 % at most).
    public static int intimidatingSpeedPercent(int power) {
        return Math.min(power, INTIMIDATING_POWER_CAP) / 5 * INTIMIDATING_SPEED_PER_5_POWER;
    }
}
