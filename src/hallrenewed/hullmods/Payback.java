package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

/** Fourteenth Battlegroup: hit back at whoever damaged the hull last. */
public final class Payback extends MoreDamage {

    private static final float SECONDS = 15f;

    public Payback() {
        super("25%", "15");
    }

    @Override
    float percent(ShipAPI ship, ShipAPI target) {
        return foe(Global.getCombatEngine(), ship) == target ? 25f : 0f;
    }

    private static ShipAPI foe(CombatEngineAPI engine, ShipAPI ship) {
        Hits.Hit hit = Hits.of(engine).on(ship);
        return hit != null && engine.getTotalElapsedTime(false) - hit.time <= SECONDS ? hit.by : null;
    }

    /** Asking every frame also starts the record of hits at the first one. */
    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        ShipAPI foe = foe(engine, ship);
        if (foe != null && foe.isAlive()) status(engine, ship, "+25% damage to " + foe.getName());
    }
}
