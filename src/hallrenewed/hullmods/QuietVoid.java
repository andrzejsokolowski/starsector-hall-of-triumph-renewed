package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

/** Void Cores: the peak performance clock stops in phase. */
public final class QuietVoid extends HallHullMod {

    @Override
    public boolean isApplicableToShip(ShipAPI ship) {
        return isPhaseShip(ship);
    }

    @Override
    public String getUnapplicableReason(ShipAPI ship) {
        return "Can only be installed on phase ships";
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        float[] used = memory(ship, () -> new float[]{ship.getTimeDeployedForCRReduction()});
        if (ship.isPhased() && ship.getTimeDeployedForCRReduction() > used[0]) ship.setTimeDeployed(used[0]);
        used[0] = ship.getTimeDeployedForCRReduction();
    }
}
