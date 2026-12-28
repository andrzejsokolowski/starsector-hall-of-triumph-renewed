package hallrenewed.hullmods;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;

/** Great Houses: faster time at high flux. */
public final class QuickPulse extends HallHullMod {

    private static final float FASTER = 1.15f, FLUX = 0.7f;

    public QuickPulse() {
        super("15%", "70%");
    }

    @Override
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
        String id = spec.getId() + "_" + ship.getId();
        boolean on = ship.getFluxLevel() > FLUX;
        if (on) {
            ship.getMutableStats().getTimeMult().modifyMult(id, FASTER);
            status(engine, ship, "Time runs 15% faster");
        } else {
            ship.getMutableStats().getTimeMult().unmodify(id);
        }
        // The rest of the battle slows down for the player, as with the game's own time systems.
        if (on && ship == engine.getPlayerShip()) engine.getTimeMult().modifyMult(id, 1f / FASTER);
        else engine.getTimeMult().unmodify(id);
    }

    @Override
    void stop(CombatEngineAPI engine, ShipAPI ship) {
        engine.getTimeMult().unmodify(spec.getId() + "_" + ship.getId());
    }
}
