package Exile.combat;

// What kind of skill a gem gives, as the game's gem tags. Supports only apply to skills
// with the tags they support (e.g. Faster Attacks: attacks only).
public enum SkillTag {
    // The last five are Steelskin's (T:activeskills steelskin ActiveSkillTypes): a guard buff
    // used at once, with a duration and a cooldown. TOTEM: a skill that puts a totem on the ground
    // (Decoy Totem; T:activeskills decoy_totem SummonsTotem). MOVEMENT and TRAVEL: a skill that moves
    // the player (Shield Charge; T:activeskills r16 shield_charge ActiveSkillTypes Movement, Travel).
    // TOTEMABLE: a skill a totem could use (Leap Slam; T:activeskills r24 leap_slam Totemable): only
    // listed, no totem uses a skill here and no support looks for it.
    // AURA and HAS_RESERVATION: a skill switched on and off that reserves mana while on (Vitality;
    // T:activeskills r241 vitality ActiveSkillTypes Aura, HasReservation). AREA_SPELL: an area spell
    // (same row): only listed.
    // WARCRY: a cast that taunts the monsters around the player and gives a buff by the monster power
    // nearby (Enduring Cry, Intimidating Cry; T:activeskills r20, r1278 ActiveSkillTypes Warcry).
    // TRIGGER: a gem whose skill is set off by something else (Flamewood Support's Avenging Flame;
    // T:gemeffects SupportFlamewood GemTags trigger): only shown on its tag line.
    ATTACK, SPELL, MELEE, STRIKE, PROJECTILE, AREA, FIRE, SLAM, PHYSICAL, BUFF, INSTANT, DURATION, GUARD, COOLDOWN,
    // ARCANE: Arcane Surge Support's gem tag (T:gemeffects r605 GemTags arcane): only shown on its tag line.
    // BOW: a skill fired from a bow (Burning Arrow; T:gemeffects r254 GemTags bow): only shown on its tag
    // line for now (the bow-only rule, T:activeskills r254 WeaponRestriction Bow, is the next Ranger slice).
    TOTEM, MOVEMENT, TRAVEL, TOTEMABLE, AURA, HAS_RESERVATION, AREA_SPELL, WARCRY, TRIGGER, ARCANE, BOW,
    // CHAOS: a skill dealing chaos damage (Viper Strike; T:activeskills r149 Chaos, T:gemeffects r164 GemTags chaos)
    // and Chance to Poison Support's gem tag (T:gemeffects r593): shown on tag lines; no support looks for it.
    CHAOS,
    // LIGHTNING and MINION: Holy Strike's (T:activeskills r1606 Lightning, Minion; T:gemeffects r1186 GemTags
    // lightning, minion): shown on its tag line; no support looks for them.
    LIGHTNING, MINION,
    // COLD and RANDOM_ELEMENT: Prismatic Burst Support's gem tags (T:gemeffects SupportPrismaticBurst GemTags cold,
    // random_element): shown on its tag line; no support looks for them.
    COLD, RANDOM_ELEMENT;

    public String getDisplayName() {
        // T:gemtags r14 Id "area" shows as "AoE" on PoE 1's gem tag lines (spec 072 audit fix).
        if (this == AREA) {
            return "AoE";
        }
        // The gem tag random_element in words (the display text is not dumped: unverified wording).
        if (this == RANDOM_ELEMENT) {
            return "Random Element";
        }
        String name = name();
        return name.charAt(0) + name.substring(1).toLowerCase();
    }
}
