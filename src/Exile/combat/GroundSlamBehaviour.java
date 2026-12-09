package Exile.combat;

import Exile.world.ZoneScene;

// Ground Slam: an area hit drawn with the game's dust, shock wave and rubble (GroundSlamArt, spec 082).
final class GroundSlamBehaviour extends AreaBehaviour {

    @Override
    void showArea(ZoneScene zone, double radius, double angle, double half) {
        zone.effects.addSlam(zone.player.getFeetX(), zone.player.getFeetY(), radius, angle, half);
    }
}
