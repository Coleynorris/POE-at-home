package Exile.combat;

// Spectral Throw: a spectral copy of the weapon flies toward the aim and back
// (PlayerCombat.updateThrownWeapons).
final class ThrownWeaponBehaviour implements SkillBehaviour {

    @Override
    public void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        combat.getThrown().throwWeapons(angle, stats);
    }
}
