package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.util.Misc;

/** Concord: better in pairs. */
public final class Duet extends HallHullMod {

    private static final float RANGE = 1500f, PERCENT = 10f;

    public Duet() {
        super("1,500", "10%", "10%");
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        String id = spec.getId();
        if (hasPartner(engine, ship)) {
            ship.getMutableStats().getFluxDissipation().modifyPercent(id, PERCENT);
            ship.getMutableStats().getMaxSpeed().modifyPercent(id, PERCENT);
            status(engine, ship, "+10% dissipation and speed");
        } else {
            ship.getMutableStats().getFluxDissipation().unmodify(id);
            ship.getMutableStats().getMaxSpeed().unmodify(id);
        }
    }

    private boolean hasPartner(CombatEngineAPI engine, ShipAPI ship) {
        for (ShipAPI other : engine.getShips()) {
            if (other.getOwner() == ship.getOwner() && other.isAlive() && !other.isFighter()
                    && other.getVariant().hasHullMod(spec.getId()) && Hits.whole(other) != Hits.whole(ship)
                    && Misc.getDistance(other.getLocation(), ship.getLocation()) <= RANGE) return true;
        }
        return false;
    }
}
