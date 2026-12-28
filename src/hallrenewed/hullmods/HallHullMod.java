package hallrenewed.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;

/** What the hullmods of the sets share. */
abstract class HallHullMod extends BaseHullMod {

    private final String[] numbers;

    /** The numbers of the description, in order. */
    HallHullMod(String... numbers) {
        this.numbers = numbers;
    }

    @Override
    public String getDescriptionParam(int index, HullSize hullSize) {
        return index < numbers.length ? numbers[index] : null;
    }

    @Override
    public final void advanceInCombat(ShipAPI ship, float amount) {
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null) return;
        if (!ship.isAlive()) stop(engine, ship);
        else if (!engine.isPaused()) fight(engine, ship, amount);
    }

    /** Every frame after the ship is destroyed. */
    void stop(CombatEngineAPI engine, ShipAPI ship) {
    }

    /** Every frame the ship is alive and the battle is running. */
    void fight(CombatEngineAPI engine, ShipAPI ship, float amount) {
    }

    /** What this hullmod remembers about one ship for this battle. */
    @SuppressWarnings("unchecked")
    <T> T memory(ShipAPI ship, java.util.function.Supplier<T> fresh) {
        String key = spec.getId() + "_memory";
        Object found = ship.getCustomData().get(key);
        if (found == null) ship.setCustomData(key, found = fresh.get());
        return (T) found;
    }

    /** A line at the lower left while the player flies the ship. */
    void status(CombatEngineAPI engine, ShipAPI ship, String text) {
        if (ship == engine.getPlayerShip()) {
            engine.maintainStatusForPlayerShip(spec.getId(), Global.getSettings().getSpriteName("ui", "icon_tactical_cr_bonus"), spec.getDisplayName(), text, false);
        }
    }

    static boolean isPhaseShip(ShipAPI ship) {
        return ship != null && ship.getHullSpec().isPhase();
    }

    /** By hull size: frigate, destroyer, cruiser, capital. Fighters count as frigates. */
    static int bySize(ShipAPI ship, int... values) {
        switch (ship.getHullSize()) {
            case CAPITAL_SHIP:
                return values[3];
            case CRUISER:
                return values[2];
            case DESTROYER:
                return values[1];
            default:
                return values[0];
        }
    }
}
